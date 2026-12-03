package org.agmas.wofen.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.agmas.wofen.item.WofenSniperItem;
import org.agmas.wofen.mixin.client.GameRendererFovAccessor;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * 狙击预瞄的倒三角标记。
 *
 * 纯客户端：屏幕 UI 天生只有自己看得见，不需要服务端同步，也不会被方块遮挡。
 * 触发条件是「主手持狙击枪且正在使用（右键按住）」，与服务端放行射击的判据一致。
 */
public final class WofenAimHud {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("Wofen-Client");
    private static int DBG = 0;

    private WofenAimHud() {
    }

    /** 与 WofenSniperItem 的服务端判据保持一致；标记穿墙显示，不做视线过滤 */
    public static final double RANGE = 20.0;
    private static final int COLOR = 0xFFCC2222;
    private static final int HALF = 5;

    public static void init() {
        HudRenderCallback.EVENT.register(WofenAimHud::render);
    }

    private static void render(GuiGraphics gfx, DeltaTracker tracker) {
        float partialTick = tracker.getGameTimeDeltaPartialTick(false);
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null) return;
        if (!me.isUsingItem()) return;
        ItemStack main = me.getMainHandItem();
        if (!(main.getItem() instanceof WofenSniperItem)) return;

        boolean dbg = (DBG++ % 20 == 0);

        Vec3 eye = me.getEyePosition();
        double rangeSqr = RANGE * RANGE;
        int nIn = 0, nNaN = 0, nOn = 0;
        float fx = 0f, fy = 0f;
        float minZ = 9e9f, maxZ = -9e9f, minW = 9e9f;
        for (Player target : mc.level.players()) {
            if (target == me || !target.isAlive() || target.isSpectator()) continue;
            if (target.isInvisible()) continue;
            // 射程口径与服务端一致：脚底距离。用头顶距离判会在 19.7~20 格
            // 亮红标却打空——服务端只认 distanceTo。
            if (me.distanceToSqr(target) > rangeSqr) continue;
            // 显示位置必须打插值，否则 20Hz 采样对 60+ 帧的相机，红三角会抽。
            Vec3 base = target.getPosition(partialTick);
            Vec3 head = base.add(0.0, target.getBbHeight() + 0.45, 0.0);
            nIn++;

            Vector3f p = worldToScreen(head.x, head.y, head.z, partialTick);
            if (Float.isNaN(p.x)) {
                nNaN++;
                continue;
            }
            int gw = mc.getWindow().getGuiScaledWidth();
            int gh = mc.getWindow().getGuiScaledHeight();
            if (p.x >= 0 && p.x <= gw && p.y >= 0 && p.y <= gh) nOn++;
            if (nIn == 1) { fx = p.x; fy = p.y; }
            double dist = Math.sqrt(me.distanceToSqr(target));
            float k = (float) Mth.clamp(1.0 - (dist / RANGE) * 0.7, 0.3, 1.0);
            drawTriangle(gfx, Math.round(p.x), Math.round(p.y), k);
        }
        if (dbg && nIn > 0) {
            Player t0 = null;
            for (Player pt : mc.level.players()) {
                if (pt != me && pt.isAlive() && !pt.isSpectator() && !pt.isInvisible()
                        && me.distanceToSqr(pt) <= rangeSqr) { t0 = pt; break; }
            }
            if (t0 != null) {
                Vec3 hd = t0.getPosition(partialTick).add(0.0, t0.getBbHeight() + 0.45, 0.0);
                Camera c0 = mc.gameRenderer.getMainCamera();
                Vec3 e0 = c0.getPosition();
                Vector3f v0 = new Vector3f((float) (hd.x - e0.x), (float) (hd.y - e0.y), (float) (hd.z - e0.z));
                c0.rotation().conjugate(new Quaternionf()).transform(v0);
                double fov0 = ((GameRendererFovAccessor) mc.gameRenderer).wofen$fov(c0, partialTick, true);
                Vector4f cl0 = new Vector4f(v0.x, v0.y, v0.z, 1.0f)
                        .mul(mc.gameRenderer.getProjectionMatrix(fov0));
            }
        }
    }

    /** 下尖的实心三角，顶点在 (cx, y)；k 为距离缩放系数，越远越小 */
    private static void drawTriangle(GuiGraphics gfx, int cx, int y, float k) {
        float half = Math.max(2.0f, HALF * k);
        for (int i = 0; i < Math.round(half); i++) {
            int w = Math.round(half) - i;
            gfx.fill(cx - w, y + i, cx + w + 1, y + i + 1, COLOR);
        }
    }

    /**
     * 世界坐标转屏幕坐标（GUI 缩放后的绝对像素）。
     * 相机空间先把点转到相机朝向，再乘投影矩阵，w<=0 表示在身后。
     */
    public static Vector3f worldToScreen(double x, double y, double z, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 eye = cam.getPosition();

        float dx = (float) (x - eye.x);
        float dy = (float) (y - eye.y);
        float dz = (float) (z - eye.z);

        Quaternionf inv = cam.rotation().conjugate(new Quaternionf());
        Vector3f v = new Vector3f(dx, dy, dz);
        inv.transform(v);

        // 必须问 GameRenderer 当前实际 FOV：疾跑、药水、视角摇晃都会改它，
        // 读 options.fov() 只是设置值，移动时三角会整体偏。
        double fov = ((GameRendererFovAccessor) mc.gameRenderer).wofen$fov(cam, partialTick, true);
        Matrix4f proj = mc.gameRenderer.getProjectionMatrix(fov);
        Vector4f clip = new Vector4f(v.x, v.y, v.z, 1.0f).mul(proj);
        if (clip.w <= 0.0f) return new Vector3f(Float.NaN, Float.NaN, -1.0f);

        clip.div(clip.w);
        int gw = mc.getWindow().getGuiScaledWidth();
        int gh = mc.getWindow().getGuiScaledHeight();
        float sx = (clip.x * 0.5f + 0.5f) * gw;
        float sy = (clip.y * -0.5f + 0.5f) * gh;
        return new Vector3f(sx, sy, clip.z);
    }
}

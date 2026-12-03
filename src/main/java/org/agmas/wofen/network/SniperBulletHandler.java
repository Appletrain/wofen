package org.agmas.wofen.network;

import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.agmas.noellesroles.gunfx.GunTracers;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.item.WofenSniperItem;

/**
 * 狙击开火的服务端结算。
 *
 * 门禁顺序与 SRE 的枪械接收器一致：旁观者 -> 主手是不是狙击 -> 是否举枪 -> 有没有子弹。
 * 子弹走物品栏（Wofen.WOFEN_BULLET），不用枪上的弹夹，所以这里自己扣。
 *
 * 2026-11-10 改（审查报告 B-03）：
 * 1) 日志与子弹计数挪到全部门禁之后——之前任何旁观者发一个 2 字节包，
 *    主线程就要扫一遍 37 格背包并同步写盘。
 * 2) GunTracers.broadcast 挪到目标校验之后——之前传任意 entityId 都会画线，
 *    躲藏玩家与旁观者的坐标能被扒出来。
 * 3) 加视线包围盒复核。穿墙是设计要求（不做方块裁剪），但必须瞄上去：
 *    之前只判 distanceTo，外挂低头看地枚举 id 就能背身秒杀。
 * 4) 加主手用法与疯魔拦截；扣完子弹补 broadcastChanges，消掉客户端弹数滞后。
 */
public class SniperBulletHandler implements ServerPlayNetworking.PlayPayloadHandler<SniperBulletPayload> {

    /** 瞄准容差：客户端准心到目标盒边缘，放宽半格容忍插值误差 */
    private static final double AIM_TOLERANCE = 0.5;

    @Override
    public void receive(SniperBulletPayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        if (player.isSpectator()) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof WofenSniperItem)) return;
        if (player.getUsedItemHand() != InteractionHand.MAIN_HAND) return;
        if (!player.isUsingItem()) return;
        if (player.getCooldowns().isOnCooldown(stack.getItem())) return;
        SREPlayerPsychoComponent psycho = SREPlayerPsychoComponent.KEY.get(player);
        if (psycho != null && psycho.getPsychoTicks() > 0) return;

        ServerLevel level = player.serverLevel();
        Entity found = level.getEntity(payload.targetId());
        Player target = null;
        if (found instanceof Player p) {
            if (p != player && p.isAlive() && !p.isSpectator()
                    && player.distanceTo(p) < WofenSniperItem.RANGE
                    && aimedAt(player, p)) {
                target = p;
            }
        }

        if (!WofenSniperItem.consumeBullet(player)) return;
        player.containerMenu.broadcastChanges();

        player.getCooldowns().addCooldown(stack.getItem(), WofenSniperItem.FIRE_COOLDOWN_TICKS);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                Wofen.SNIPER_SHOOT_SOUND, SoundSource.PLAYERS, 10.0f, 1.0f);
        // 打空也画线：targetId 为 -1 时组件内部回落到视线方向。
        GunTracers.broadcast(player, target, 200.0d);

        if (target != null) {
            GameUtils.killPlayer(target, true, player, GameConstants.DeathReasons.SNIPER_RIFLE);
        }
    }

    /**
     * 视线是否穿过目标的容差盒。
     * 只判射线与包围盒相交，不做方块裁剪——穿墙是这个技能的设计。
     * 拦的是「没瞄就传 id」这条路：外挂可以背身、可以低头。
     */
    private static boolean aimedAt(ServerPlayer from, Player target) {
        Vec3 eye = from.getEyePosition();
        Vec3 look = from.getLookAngle();
        if (look.lengthSqr() < 1e-6) return false;
        Vec3 end = eye.add(look.normalize().scale(WofenSniperItem.RANGE + 2.0));
        AABB box = target.getBoundingBox().inflate(AIM_TOLERANCE);
        return box.clip(eye, end).isPresent();
    }
}

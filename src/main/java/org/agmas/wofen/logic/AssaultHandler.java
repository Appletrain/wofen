package org.agmas.wofen.logic;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.game.roles.killer.WofenRole;
import org.agmas.wofen.item.WofenKnifeItem;

/**
 * 突袭：蹲下蓄力 2 秒给出就绪提示（3 秒内有效），此时按技能键向前飞扑。
 * 飞扑途中撞到 2.2 格内的玩家，若主手是刀则消耗一把直接击杀。冷却 30 秒。
 */
public class AssaultHandler {

    public static final int COOLDOWN_TICKS = 600;
    public static final int CHARGE_TICKS = 40;
    public static final int ARMED_TICKS = 60;
    public static final int LEAP_TICKS = 16;
    public static final double LEAP_SPEED = 1.6;
    public static final double REACH = 2.2;
    /** 飞扑判定的竖直容差：比水平方向收紧，避免隔一层楼击杀。 */
    public static final double REACH_Y = 1.5;
    /** 飞扑竖直速度的衰减量：服务端读不到客户端累积的重力，必须自己攒。 */
    public static final double LEAP_GRAVITY = 0.07;
    /** 飞扑水平速度每 tick 的衰减量：起跳 1.6，十六 tick 收到 0.25 封底。 */
    public static final double LEAP_DRAG = 0.09;
    public static final double LEAP_MIN_HSPEED = 0.25;

    private static final Map<UUID, Integer> CROUCH = new HashMap<>();
    private static final Map<UUID, Long> ARMED_UNTIL = new HashMap<>();
    private static final Set<UUID> NOTIFIED = new HashSet<>();
    private static final Map<UUID, Long> LEAP_UNTIL = new HashMap<>();
    private static final Map<UUID, Vec3> LEAP_DIR = new HashMap<>();
    private static final Set<UUID> LEAP_HIT = new HashSet<>();
    /**
     * 飞扑期间自维护的竖直速度。
     * 不能读 sp.getDeltaMovement().y：服务端 ServerPlayer 的 delta 每 tick 被客户端上报的
     * 移动包覆盖，读到的永远是当刻的位移量，攒不出重力。
     */
    private static final Map<UUID, Double> LEAP_VY = new HashMap<>();
    /** 飞扑期间的水平速度，每 tick 递减。 */
    private static final Map<UUID, Double> LEAP_HSPEED = new HashMap<>();

    /**
     * 击杀后要刷新的冷却，延到下一 tick 再清。
     * 原因：useUnified 在 handler 返回 true 之后才调 markSkillUsed 写回 600 tick，
     * 在 handler 内部清会被这一句覆盖，HUD 仍显示剩满冷却。
     */
    private static final Set<UUID> PENDING_CLEAR = new HashSet<>();

    public static void init() {
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> clearAll(handler.player.getUUID()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            CROUCH.clear();
            ARMED_UNTIL.clear();
            NOTIFIED.clear();
            LEAP_UNTIL.clear();
            LEAP_DIR.clear();
            LEAP_VY.clear();
            LEAP_HSPEED.clear();
            LEAP_HIT.clear();
            PENDING_CLEAR.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long now = server.overworld().getGameTime();
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                UUID id = sp.getUUID();
                if (!isWofen(sp)) {
                    clearAll(id);
                    continue;
                }
                if (PENDING_CLEAR.remove(id)) {
                    SREAbilityPlayerComponent.KEY.get(sp).resetAllCooldowns();
                }
                tickCharge(sp, now);
                tickLeap(sp, now);
            }
        });
    }

    private static void tickCharge(ServerPlayer sp, long now) {
        UUID id = sp.getUUID();
        if (sp.isShiftKeyDown()) {
            int t = CROUCH.merge(id, 1, Integer::sum);
            if (t >= CHARGE_TICKS && !isArmed(sp, now) && NOTIFIED.add(id)) {
                ARMED_UNTIL.put(id, now + ARMED_TICKS);
                sp.displayClientMessage(Component.literal("突袭就绪 按技能键飞扑")
                        .withStyle(ChatFormatting.AQUA), true);
            }
        } else {
            CROUCH.remove(id);
        }
        Long until = ARMED_UNTIL.get(id);
        if (until != null && now >= until) {
            ARMED_UNTIL.remove(id);
            NOTIFIED.remove(id);
            CROUCH.remove(id);
        }
    }

    private static boolean isArmed(ServerPlayer sp, long now) {
        Long until = ARMED_UNTIL.get(sp.getUUID());
        return until != null && now < until;
    }

    private static void tickLeap(ServerPlayer sp, long now) {
        UUID id = sp.getUUID();
        Long until = LEAP_UNTIL.get(id);
        if (until == null) return;
        if (now >= until || LEAP_HIT.contains(id)) {
            stopGlide(sp);
            return;
        }
        sp.setSharedFlag(7, true);
        Vec3 dir = LEAP_DIR.get(id);
        if (dir != null && !LEAP_HIT.contains(id)) {
            double vy = LEAP_VY.getOrDefault(id, 0.0);
            LEAP_VY.put(id, Math.max(vy - LEAP_GRAVITY, -0.95));
            double h = LEAP_HSPEED.getOrDefault(id, LEAP_SPEED);
            LEAP_HSPEED.put(id, Math.max(h - LEAP_DRAG, LEAP_MIN_HSPEED));
            Vec3 keep = new Vec3(dir.x * h, vy, dir.z * h);
            sp.setDeltaMovement(keep);
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp.getId(), keep));
        }
        ServerPlayer hit = findHit(sp);
        if (hit == null) return;
        LEAP_HIT.add(id);
        LEAP_UNTIL.remove(id);
        ItemStack stack = findKnife(sp);
        if (stack != null) {
            stack.shrink(1);
            GameUtils.killPlayer(hit, true, sp, GameConstants.DeathReasons.KNIFE);
            // 不能在这里直接清：useUnified 会在本次 use 返回 true 后再写回冷却。
            // 登记到下一 tick 清，那时 markSkillUsed 已经执行完毕。
            PENDING_CLEAR.add(id);
        }
        stopGlide(sp);
        sp.setDeltaMovement(Vec3.ZERO);
        sp.connection.send(new ClientboundSetEntityMotionPacket(sp.getId(), Vec3.ZERO));
        sp.level().playSound(null, hit.getX(), hit.getY(), hit.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.9f, 0.9f);
    }

    public static boolean activeUse(RoleSkill.RoleSkillContext ctx) {
        ServerPlayer sp = ctx.player();
        if (sp == null || sp.isSpectator()) return false;
        long now = sp.level().getGameTime();
        if (!isArmed(sp, now)) return false;
        Vec3 dir = sp.getLookAngle();
        if (dir.lengthSqr() < 1e-6) return false;
        dir = dir.normalize();
        UUID id = sp.getUUID();
        clearCharge(id);
        Vec3 push = dir.scale(LEAP_SPEED);
        if (push.y < 0.18) {
            push = new Vec3(push.x, 0.18, push.z);
        }
        sp.setDeltaMovement(push);
        sp.connection.send(new ClientboundSetEntityMotionPacket(sp.getId(), push));
        sp.setSharedFlag(7, true);
        LEAP_UNTIL.put(id, now + LEAP_TICKS);
        LEAP_DIR.put(id, dir);
        LEAP_VY.put(id, push.y);
        LEAP_HSPEED.put(id, LEAP_SPEED);
        LEAP_HIT.remove(id);
        sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.9f, 0.8f);
        return true;
    }

    /**
     * 找一把可消耗的刀：直接扫整个背包（含快捷栏，主手也在这个范围内）。
     * 空手但背包里有军刀也算——2026-11-07 主人定：物品栏里面有军刀，空手也能杀。
     */
    private static ItemStack findKnife(ServerPlayer sp) {
        var inv = sp.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.getItem() instanceof WofenKnifeItem) {
                return s;
            }
        }
        return null;
    }

    /** 供 FallFlyingLockMixin 判窗口：只有飞扑那 16 tick 需要豁免原版的 flag 7 写回。 */
    public static boolean isLeaping(UUID id) {
        return LEAP_UNTIL.containsKey(id) && !LEAP_HIT.contains(id);
    }

    private static void stopGlide(ServerPlayer sp) {
        UUID id = sp.getUUID();
        LEAP_UNTIL.remove(id);
        LEAP_DIR.remove(id);
        LEAP_VY.remove(id);
        LEAP_HSPEED.remove(id);
        sp.setSharedFlag(7, false);
    }

    private static void clearCharge(UUID id) {
        CROUCH.remove(id);
        ARMED_UNTIL.remove(id);
        NOTIFIED.remove(id);
    }

    private static void clearAll(UUID id) {
        clearCharge(id);
        LEAP_UNTIL.remove(id);
        LEAP_DIR.remove(id);
        LEAP_VY.remove(id);
        LEAP_HSPEED.remove(id);
        LEAP_HIT.remove(id);
        PENDING_CLEAR.remove(id);
    }

    /** 飞扑命中：扫掠上一 tick 到本 tick 的线段，并做方块遮挡检测。 */
    private static ServerPlayer findHit(ServerPlayer sp) {
        Vec3 from = new Vec3(sp.xo, sp.yo, sp.zo);
        Vec3 to = sp.position();
        Vec3 eye = sp.getEyePosition();
        ServerPlayer best = null;
        double bestSq = Double.MAX_VALUE;
        for (ServerPlayer other : sp.serverLevel().getPlayers(
                p -> p != sp && p.isAlive() && !p.isSpectator())) {
            AABB box = other.getBoundingBox().inflate(REACH, REACH_Y, REACH);
            if (!box.contains(from) && !box.contains(to) && box.clip(from, to).isEmpty()) continue;
            // 遮挡判定必须从我到目标，不是从我的上一 tick 位置到本 tick 位置
            HitResult wall = sp.serverLevel().clip(new ClipContext(eye, other.getEyePosition(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sp));
            if (wall.getType() != HitResult.Type.MISS) continue;
            double d = sp.distanceToSqr(other);
            if (d < bestSq) {
                bestSq = d;
                best = other;
            }
        }
        return best;
    }

    private static boolean isWofen(ServerPlayer sp) {
        var wc = SREGameWorldComponent.KEY.get(sp.level());
        return wc != null && WofenRole.WOFEN.equals(wc.getRole(sp));
    }
}

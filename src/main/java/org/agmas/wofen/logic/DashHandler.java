package org.agmas.wofen.logic;

import io.wifi.starrailexpress.api.RoleSkill;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** 冲刺：冷却 30 秒，方向读视线。
 *
 * 实际位移不是 6 格：这里只 setDeltaMovement 一次，之后按原版地面摩擦逐 tick 衰减，
 * 实测约 3.19 格。要真给 6 格得改成逐 tick 推进，光调这个常数做不到。 */
public class DashHandler {

    public static final int COOLDOWN_TICKS = 600;
    public static final double DASH_SPEED = 1.45;

    public static boolean activeUse(RoleSkill.RoleSkillContext ctx) {
        ServerPlayer sp = ctx.player();
        if (sp == null || sp.isSpectator()) return false;
        Vec3 look = sp.getLookAngle();
        Vec3 dir = new Vec3(look.x, 0.0, look.z);
        if (dir.lengthSqr() < 1e-4) return false;
        dir = dir.normalize();
        Vec3 delta = sp.getDeltaMovement();
        Vec3 push = new Vec3(dir.x * DASH_SPEED, delta.y, dir.z * DASH_SPEED);
        sp.setDeltaMovement(push);
        sp.setSprinting(true);
        sp.connection.send(new ClientboundSetEntityMotionPacket(sp.getId(), push));
        sp.level().playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.4f);
        return true;
    }
}

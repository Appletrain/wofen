package org.agmas.wofen.client;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 沿视线找准心指向的最近目标。
 *
 * 判定是射线与实体包围盒求交（clip），不是垂距近似 —— 准心压到谁身上就是谁。
 * 不做方块遮挡检测：狙击要求穿墙。
 */
public final class WofenAimTarget {

    private WofenAimTarget() {
    }

    public static EntityHitResult find(Player shooter, double range) {
        Level level = shooter.level();
        Vec3 eye = shooter.getEyePosition();
        Vec3 look = shooter.getViewVector(1.0f);
        Vec3 end = eye.add(look.scale(range));
        AABB search = new AABB(eye, end).inflate(1.0);

        Predicate<Entity> filter = e -> e instanceof Player p && p != shooter && p.isAlive() && !p.isSpectator();

        EntityHitResult best = null;
        double bestDist = range * range;
        for (Entity e : level.getEntities(shooter, search, filter)) {
            Optional<Vec3> hit = e.getBoundingBox().inflate(0.1).clip(eye, end);
            if (hit.isEmpty()) continue;
            double d = eye.distanceToSqr(hit.get());
            if (d >= bestDist) continue;
            bestDist = d;
            best = new EntityHitResult(e, hit.get());
        }
        return best;
    }
}

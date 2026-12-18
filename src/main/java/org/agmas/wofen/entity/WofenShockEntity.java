package org.agmas.wofen.entity;

import io.wifi.starrailexpress.content.entity.no_water_influenced.NoHeavyWaterInfluencedThrowableItemProjectile;
import io.wifi.starrailexpress.contract.match.PlayerParticipation;
import io.wifi.starrailexpress.index.TMMParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.agmas.noellesroles.init.ModEffects;
import org.agmas.wofen.network.WofenDelayPayload;
import org.agmas.wofen.Wofen;

/**
 * 震撼弹实体。碰到方块或实体即爆，半径内所有存活玩家禁移动禁转向一秒。
 */
public class WofenShockEntity extends NoHeavyWaterInfluencedThrowableItemProjectile {

    private static final double RADIUS = 5.0;
    private static final int BAN_TICKS = 20;

    /** 迟滞时长（毫秒）。期内移动与视角落后 1 秒生效。 */
    private static final int DELAY_MS = 3000;

    public WofenShockEntity(EntityType<? extends NoHeavyWaterInfluencedThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Wofen.WOFEN_GRENADE;
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!(level() instanceof ServerLevel server)) return;
        AABB box = new AABB(getX() - RADIUS, getY() - RADIUS, getZ() - RADIUS,
                getX() + RADIUS, getY() + RADIUS, getZ() + RADIUS);
        for (ServerPlayer player : server.getEntitiesOfClass(ServerPlayer.class, box)) {
            if (!PlayerParticipation.isActive(player)) continue;
            if (player.distanceToSqr(this) > RADIUS * RADIUS) continue;
            player.addEffect(new MobEffectInstance(ModEffects.MOVE_BANED, BAN_TICKS, 0));
            player.addEffect(new MobEffectInstance(ModEffects.TURN_BANED, BAN_TICKS, 0));
            ServerPlayNetworking.send(player, new WofenDelayPayload(DELAY_MS));
        }
        server.playSound(null, blockPosition(), Wofen.SHOCK_SOUND,
                SoundSource.PLAYERS, 3.75f, 1.0f);
        server.sendParticles(TMMParticles.BIG_EXPLOSION, getX(), getY(), getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        discard();
    }
}

package org.agmas.wofen.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.item.WofenSniperItem;

/**
 * 预瞄滴滴声的服务端转发。
 *
 * 门禁与开火同款：旁观者 -> 主手是狙击 -> 正在举枪。
 * 过门后遍历所有玩家，凡是落在射程内、活着、非旁观、非隐身的都各发一声，
 * 开枪的人自己不在被通知之列。
 */
public class SniperAimHandler implements ServerPlayNetworking.PlayPayloadHandler<SniperAimPayload> {

    @Override
    public void receive(SniperAimPayload payload, ServerPlayNetworking.Context context) {
        ServerPlayer player = context.player();
        if (player.isSpectator()) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof WofenSniperItem)) return;
        if (!player.isUsingItem()) return;

        ServerLevel level = player.serverLevel();
        for (ServerPlayer target : level.players()) {
            if (target == player) continue;
            if (!target.isAlive() || target.isSpectator()) continue;
            if (target.isInvisible()) continue;
            if (player.distanceTo(target) > WofenSniperItem.RANGE) continue;
            target.connection.send(new ClientboundSoundPacket(
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(Wofen.SNIPER_AIM_SOUND), SoundSource.PLAYERS,
                    target.getX(), target.getY(), target.getZ(),
                    0.45f, 1.0f, level.random.nextLong()));
        }
    }
}

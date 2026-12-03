package org.agmas.wofen.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.agmas.wofen.Wofen;

/**
 * 预瞄心跳：瞄准中每 10 tick 发一次。无字段。
 * 服务端据此给所有被扫到的玩家各发一声滴滴，开枪的人自己听不到。
 */
public record SniperAimPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SniperAimPayload> TYPE =
            new CustomPacketPayload.Type<>(Wofen.id("sniper_aim"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SniperAimPayload> STREAM_CODEC =
            StreamCodec.unit(new SniperAimPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

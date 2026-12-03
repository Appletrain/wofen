package org.agmas.wofen.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.agmas.wofen.Wofen;

/**
 * 震撼弹迟滞信号：告诉客户端从现在起输入落后 1 秒，持续 ms 毫秒。
 * 只带时长，延迟量写死在客户端，省掉两端时钟对齐。
 */
public record WofenDelayPayload(int ms) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<WofenDelayPayload> TYPE =
            new CustomPacketPayload.Type<>(Wofen.id("input_delay"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WofenDelayPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, WofenDelayPayload::ms, WofenDelayPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

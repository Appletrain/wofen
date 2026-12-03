package org.agmas.wofen.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.agmas.wofen.Wofen;

/**
 * 撬门信号：服务端撬成功时发给自己，客户端据此记下起点，画物品冷却遮罩。
 * 不带时间戳——客户端收到即开始计时，用本机时钟，天然对齐，省掉两端时钟偏差。
 */
public record HammerPryPayload() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<HammerPryPayload> TYPE =
            new CustomPacketPayload.Type<>(Wofen.id("hammer_pry"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HammerPryPayload> STREAM_CODEC =
            StreamCodec.unit(new HammerPryPayload());

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

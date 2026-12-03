package org.agmas.wofen.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.agmas.wofen.Wofen;

/**
 * 狙击开火。客户端算好目标后发包，targetId 为 -1 表示朝空气放枪（仍然消耗子弹并播枪声）。
 * 只用 ID 不传坐标：命中判定在客户端算，服务端只复核距离与手持物，这样天然穿墙。
 */
public record SniperBulletPayload(int targetId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SniperBulletPayload> TYPE =
            new CustomPacketPayload.Type<>(Wofen.id("sniper_bullet"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SniperBulletPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, p) -> buf.writeVarInt(p.targetId()),
                    buf -> new SniperBulletPayload(buf.readVarInt()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

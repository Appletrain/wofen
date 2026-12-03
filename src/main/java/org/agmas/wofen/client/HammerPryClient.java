package org.agmas.wofen.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.agmas.wofen.item.WofenHammerItem;
import org.agmas.wofen.network.HammerPryPayload;

/**
 * 动力锤撬门冷却的客户端计时。
 *
 * 只服务一个事：让物品格上那层原版遮罩画出来，同时不占原版物品冷却表——
 * 原版物品冷却会连右键蓄力一起挡住，那是另一条通道。
 * 起点取收到包的本地时刻，长度取 PRY_COOLDOWN_TICKS，与服务端同一常量。
 */
public final class HammerPryClient {

    private static long pryStartMs = 0L;

    private HammerPryClient() {
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(HammerPryPayload.TYPE,
                (payload, context) -> context.client().execute(
                        () -> pryStartMs = System.currentTimeMillis()));
    }

    /** 撬门冷却剩余比例，1.0 满、0.0 无。没有记录时返 0。 */
    public static float remainingPercent() {
        if (pryStartMs <= 0L) return 0.0f;
        long total = WofenHammerItem.PRY_COOLDOWN_TICKS * 50L;
        long elapsed = System.currentTimeMillis() - pryStartMs;
        if (elapsed >= total) {
            pryStartMs = 0L;
            return 0.0f;
        }
        if (elapsed < 0L) return 0.0f;
        return 1.0f - (float) elapsed / (float) total;
    }
}

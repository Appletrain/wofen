package org.agmas.wofen.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.item.WofenSniperItem;
import org.agmas.wofen.network.SniperAimPayload;

/**
 * 预瞄心跳：瞄准中每 INTERVAL_TICKS 发一拍，具体谁被扫到由服务端遍历决定。
 * 只在举枪时发，放下立即停，不发多余的包。
 */
public final class SniperAimNotify {

    private static final int INTERVAL_TICKS = 23; // 1.15s，短于 sniper_aim.ogg 的 1.184s，前一拍未完下一拍即起 // 1.2s，对齐 sniper_aim.ogg 的 1.18s 长度
    private static int cooldown = 0;

    private SniperAimNotify() {
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(SniperAimNotify::tick);
    }

    private static void tick(Minecraft mc) {
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null) {
            cooldown = 0;
            return;
        }
        ItemStack main = me.getMainHandItem();
        if (!me.isUsingItem() || !(main.getItem() instanceof WofenSniperItem)) {
            cooldown = 0;
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        cooldown = INTERVAL_TICKS;
        ClientPlayNetworking.send(new SniperAimPayload());
    }
}

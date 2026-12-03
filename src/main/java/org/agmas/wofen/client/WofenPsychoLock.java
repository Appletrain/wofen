package org.agmas.wofen.client;

import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.agmas.wofen.Wofen;

/**
 * 疯魔期间把手锁在沃芬的刀或锤上。
 *
 * 原版 SREPlayerPsychoComponent.clientTick 会把手锁到 role.getPsychoItem()，
 * 而那个方法无参、一个角色只能返回一件，救不了「两种疯魔各用一把」。
 * 这里不碰它：原版锁球棒时背包里没有球棒，扫一轮就结束，不与我们抢。
 * 我们只在背包里找到太刀或动力锤时把它切到手上。
 */
public class WofenPsychoLock {

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(WofenPsychoLock::tick);
    }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        SREPlayerPsychoComponent comp = SREPlayerPsychoComponent.KEY.get(p);
        if (comp == null || comp.getPsychoTicks() <= 0) return;
        if (!p.isAlive() || p.isSpectator()) return;
        for (int i = 0; i < 9; i++) {
            var stack = p.getInventory().getItem(i);
            if (stack.is(Wofen.WOFEN_SABRE) || stack.is(Wofen.WOFEN_HAMMER)) {
                p.getInventory().selected = i;
                return;
            }
        }
    }
}

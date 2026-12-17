package org.agmas.wofen.client;

import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.agmas.wofen.Wofen;

/**
 * 疯魔期间锁手：太刀/动力锤在快捷栏里就不许换槽。
 * 原版 SRE 的 clientTick 只会把槽位拉回 role.getPsychoItem()（球棒），
 * 沃芬的两种疯魔武器都在自己背包里，靠每 tick 抢槽位才能锁住——
 * 那会跟玩家滚轮/快捷键抢，且每帧写状态。改成直接拦输入入口。
 */
public final class WofenPsychoGuard {
    private WofenPsychoGuard() {}

    public static boolean locksHotbar(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return false;
        if (!p.isAlive() || p.isSpectator()) return false;
        SREPlayerPsychoComponent comp = SREPlayerPsychoComponent.KEY.get(p);
        if (comp == null || comp.getPsychoTicks() <= 0) return false;
        for (int i = 0; i < 9; i++) {
            var stack = p.getInventory().getItem(i);
            if (stack.is(Wofen.WOFEN_SABRE) || stack.is(Wofen.WOFEN_HAMMER)) return true;
        }
        return false;
    }
}

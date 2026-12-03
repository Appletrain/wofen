package org.agmas.wofen.logic;

import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.Wofen;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 疯魔结束兜底清武器。
 *
 * SREPlayerPsychoComponent.stopPsycho 调 onPsychoOver 前有两个前置门：
 * checkIsGameRunning() 与 GameUtils.isPlayerAliveAndSurvival()。
 * 玩家死着结束疯魔时第二个门为假，角色钩子根本不执行，
 * 自己发的太刀与动力锤就留在背包里。这里兜住。
 *
 * 只在「上一刻疯魔中、这一刻结束」那一次清。不能每 tick 按
 * psychoTicks <= 0 无脑清——购买流程是先发武器再进疯魔，
 * 任何时刻误读成 0 都会把刚发的武器抹掉。
 */
public class PsychoWeaponCleaner {

    private static final Set<UUID> WAS_ACTIVE = new HashSet<>();
    private static int tick;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tick % 5 != 0) return;
            Set<UUID> nowActive = new HashSet<>();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                SREPlayerPsychoComponent comp = SREPlayerPsychoComponent.KEY.get(p);
                boolean active = comp != null && comp.getPsychoTicks() > 0;
                UUID id = p.getUUID();
                if (active) {
                    nowActive.add(id);
                    continue;
                }
                if (!WAS_ACTIVE.contains(id)) continue;
                var inv = p.getInventory();
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack st = inv.getItem(i);
                    if (st.is(Wofen.WOFEN_SABRE) || st.is(Wofen.WOFEN_HAMMER)) {
                        inv.setItem(i, ItemStack.EMPTY);
                    }
                }
                Wofen.LOGGER.info("[wofen] psycho over, weapons cleared for {}", p.getName().getString());
            }
            WAS_ACTIVE.clear();
            WAS_ACTIVE.addAll(nowActive);
        });
    }
}

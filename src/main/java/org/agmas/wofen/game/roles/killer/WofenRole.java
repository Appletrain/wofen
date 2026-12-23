package org.agmas.wofen.game.roles.killer;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import io.wifi.starrailexpress.api.NormalRole;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.cca.SREPlayerShopComponent;
import io.wifi.starrailexpress.index.TMMItems;
import io.wifi.starrailexpress.util.ShopEntry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.logic.BloodthirstHandler;
import org.agmas.wofen.logic.WofenSkills;

/**
 * 沃芬 —— 杀手阵营
 *
 * 商店：制式小刀 75 / 震撼弹 100 / 关灯 100 / 重型狙击枪 175 / 狙击枪子弹 200
 *       撬棍 35 / 疯魔·太刀 400 / 疯魔·动力锤 500
 */
public class WofenRole extends NormalRole {

    public static final ResourceLocation WOFEN_ID = Wofen.id("wofen");
    public static final int WOFEN_COLOR = new Color(64, 72, 96).getRGB();

    public static final SRERole WOFEN;

    public WofenRole(ResourceLocation identifier, int color, boolean isInnocent, boolean canUseKiller,
            SRERole.MoodType moodType, int maxSprintTime, boolean canSeeTime) {
        super(identifier, color, isInnocent, canUseKiller, moodType, maxSprintTime, canSeeTime);
    }

    static {
        WOFEN = new WofenRole(
                WOFEN_ID,
                WOFEN_COLOR,
                false,
                true,
                SRERole.MoodType.FAKE,
                Integer.MAX_VALUE,
                true
        )
                .setOccupiedRoleCount(1)
                .setCanBeRandomedByOtherRoles(true)
                .setCanSetSpawnInfoInConfig(false)
                .setDefaultMax(1)
                .setDefaultEnableChance(10000)
                .setCanSeeCoin(true);
    }

    public static void init() {
        WofenSkills.init();
        BloodthirstHandler.init();
        org.agmas.wofen.logic.PsychoWeaponCleaner.init();
        org.agmas.wofen.logic.AssaultHandler.init();
    }

    /**
     * 开局自带一把重型狙击枪，不带子弹。
     *
     * 走 getDefaultItems 而不是往 RoleInitialItems.INITIAL_ITEMS_MAP 注册：
     * addInitialItemsForRole 是二选一——map 里有这个角色就用 map，没有才回落
     * role.getDefaultItems()。沃芬不注册那张 map，覆写这里就够。
     * 调用链：SREMurderGameMode 分配完角色 → ModdedRoleAssigned.EVENT → addInitialItemsForRole
     * → MCItemsUtils.insertStackInFreeSlot。目标玩家是刚定位的，不会重连重发。
     *
     * 同时 ChangeRoleCommand.executeClear 也遍历这个方法，清角色时一并清掉。
     */
    @Override
    public List<ItemStack> getDefaultItems() {
        List<ItemStack> out = new ArrayList<>(1);
        out.add(new ItemStack(Wofen.WOFEN_SNIPER));
        return out;
    }

    /**
     * 沃芬商店。
     *
     * 走实例方法覆写，不往 ShopContent.customEntries 注册——那张 map 会被
     * 开局注册时 clear() 冲掉，覆写冲不掉。
     */
    @Override
    public List<ShopEntry> getShopEntries() {
        List<ShopEntry> out = new ArrayList<>(8);
        out.add(new ShopEntry(new ItemStack(Wofen.WOFEN_DAGGER), 75, ShopEntry.Type.WEAPON));
        out.add(new ShopEntry(new ItemStack(Wofen.WOFEN_GRENADE), 100, ShopEntry.Type.WEAPON));
        out.add(new ShopEntry("item/trainmurdermystery/blackout", new ItemStack(TMMItems.BLACKOUT), 100, ShopEntry.Type.TOOL));
        out.add(new ShopEntry(new ItemStack(Wofen.WOFEN_SNIPER), 175, ShopEntry.Type.WEAPON));
        out.add(new ShopEntry(new ItemStack(Wofen.WOFEN_BULLET), 200, ShopEntry.Type.WEAPON));
        out.add(new ShopEntry(new ItemStack(TMMItems.CROWBAR), 35, ShopEntry.Type.TOOL));
        out.add(psychoEntry(Wofen.WOFEN_SABRE, 400));
        out.add(psychoEntry(Wofen.WOFEN_HAMMER, 500));
        return out;
    }

    /**
     * 疯魔条目：图标就是买到的武器本身，价格区分，买下后发武器并启动疯魔。
     *
     * 图标不能用原版疯魔道具：habi_role_port 的 InstantEffectShopBuyMixin
     * 在 tryBuy 里用 @Redirect 接管了 onBuy，先调 InstantEffectShopItems.tryActivate，
     * 那里按引用比对认 BLACKOUT / PSYCHO_MODE / MONITOR_BROKEN 三样，命中就直接返回、
     * 我们的 onBuy 根本走不到。图标换成武器后 tryActivate 返 null，会回落调 onBuy。
     *
     * 不覆写 onPsychoGiveItem 去发武器——那一步发生在疯魔真正开始之后，
     * 且拿不到「玩家买的是哪一种」。改成购买时就发，疯魔一开始手上就有。
     */
    private static ShopEntry psychoEntry(Item weapon, int price) {
        return new ShopEntry(new ItemStack(weapon), price, ShopEntry.Type.WEAPON) {
            @Override
            public boolean canBuy(Player player) {
                if (SREPlayerPsychoComponent.KEY.get(player).getPsychoTicks() > 0) {
                    return false;
                }
                if (player.getCooldowns().isOnCooldown(TMMItems.PSYCHO_MODE)) {
                    return false;
                }
                return freeHotbarSlot(player) >= 0 && super.canBuy(player);
            }

            @Override
            public boolean onBuy(Player player) {
                if (SREPlayerPsychoComponent.KEY.get(player).getPsychoTicks() > 0) {
                    return false;
                }
                if (freeHotbarSlot(player) < 0) {
                    return false;
                }
                if (player.getCooldowns().isOnCooldown(TMMItems.PSYCHO_MODE)) {
                    return false;
                }
                // 顺序必须是「先塞武器、刷包，再启动疯魔」。
                // usePsychoMode 内部立刻发 TriggerStatusBarPayload("Psycho")，
                // 客户端收到那一刻按背包里有没有太刀/动力锤决定状态条名字。
                // 反过来的话，多人联机下名字恒为原版，等槽位包到了也不会重算。
                int slot = freeHotbarSlot(player);
                if (slot < 0) {
                    return false;
                }
                int prevSlot = player.getInventory().selected;
                player.getInventory().setItem(slot, new ItemStack(weapon));
                player.containerMenu.broadcastChanges();
                player.getInventory().selected = slot;
                ((ServerPlayer) player).connection.send(new ClientboundSetCarriedItemPacket(slot));

                boolean ok = SREPlayerShopComponent.usePsychoMode(player);
                if (!ok) {
                    // 启动失败要把刚发的武器收回去，否则白送一把。
                    player.getInventory().setItem(slot, ItemStack.EMPTY);
                    player.getInventory().selected = prevSlot;
                    ((ServerPlayer) player).connection.send(new ClientboundSetCarriedItemPacket(prevSlot));
                 player.containerMenu.broadcastChanges();
                    org.agmas.wofen.Wofen.LOGGER.info("[wofen] psycho buy aborted, weapon rolled back {}", weapon);
                    return false;
                }
                int ticks = SREPlayerPsychoComponent.KEY.get(player).getPsychoTicks();
                org.agmas.wofen.Wofen.LOGGER.info(
                        "[wofen] psycho buy ok ticks={} slot={} weapon={}", ticks, slot, weapon);
                return true;
            }
        };
    }


    /** 疯魔武器只有落进快捷栏才能被客户端锁手找到（WofenPsychoGuard 只扫 0..8）。 */
    private static int freeHotbarSlot(Player player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).isEmpty()) return i;
        }
        return -1;
    }

    /** 疯魔武器由商店发放，这里不再额外塞球棒。 */
    @Override
    public boolean onPsychoGiveItem(Player player, SREPlayerPsychoComponent component) {
        return true;
    }

    /** stopPsycho 只清 getPsychoItem() 那一种，自己发的要自己清。 */
    @Override
    public void onPsychoOver(Player player, SREPlayerPsychoComponent component) {
        clearAll(player, Wofen.WOFEN_SABRE);
        clearAll(player, Wofen.WOFEN_HAMMER);
    }

    private static void clearAll(Player player, Item item) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(item)) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        player.containerMenu.broadcastChanges();
    }
}

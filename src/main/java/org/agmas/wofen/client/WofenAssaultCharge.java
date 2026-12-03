package org.agmas.wofen.client;

import io.wifi.starrailexpress.api.ChargeableItem;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.game.roles.killer.WofenRole;

import java.util.List;

/**
 * 军刀的蓄力条来源。
 * 走 ChargeableItemRegistry，StaminaRenderer 只对已注册的物品画条。
 *
 * 只有「选中突击且蹲下」才算飞扑蓄力（40 tick）；其余时候按原版刀的 8 tick 走，
 * 这样切到冲刺时军刀照常能捅人，条也照常出。
 *
 * 蹲满之后必须能回落：服务端 ARMED_UNTIL 只给 60 tick，过期会把蓄力清零重来。
 * 客户端原来加到 40 就永远停住，条恒满而服务端其实已归零——按同一节律循环。
 */
public class WofenAssaultCharge implements ChargeableItem {

    public static final int LEAP_CHARGE_TICKS = 40;
    public static final int KNIFE_CHARGE_TICKS = 8;
    /** 与服务端 AssaultHandler.ARMED_TICKS 一致：蓄满后保持 60 tick 有效 */
    public static final int ARMED_TICKS = 60;
    private static final int CYCLE = LEAP_CHARGE_TICKS + ARMED_TICKS;

    private static int crouchTicks = 0;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(WofenAssaultCharge::clientTick);
    }

    private static void clientTick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p != null && p.isShiftKeyDown() && selectedIsAssault(p)) {
            crouchTicks++;
            if (crouchTicks > CYCLE) crouchTicks = 0;
        } else {
            crouchTicks = 0;
        }
    }

    private static boolean selectedIsAssault(LocalPlayer p) {
        List<RoleSkill.Definition> sel = RoleSkill.getSelectableDefinitions(WofenRole.WOFEN);
        if (sel.isEmpty()) return false;
        int idx = Math.floorMod(SREAbilityPlayerComponent.KEY.get(p).getSelectedSkill(), sel.size());
        return sel.get(idx).id().equals(org.agmas.wofen.Wofen.id("assault"));
    }

    @Override
    public int getMaxChargeTime(ItemStack stack, Player player) {
        if (player instanceof LocalPlayer lp && lp.isShiftKeyDown() && selectedIsAssault(lp)) {
            return LEAP_CHARGE_TICKS;
        }
        return KNIFE_CHARGE_TICKS;
    }

    @Override
    public float getChargePercentage(ItemStack stack, Player player, int ticksUsing) {
        if (player instanceof LocalPlayer lp && lp.isShiftKeyDown() && selectedIsAssault(lp)) {
            return Math.min(1.0f, crouchTicks / (float) LEAP_CHARGE_TICKS);
        }
        return Math.min(1.0f, ticksUsing / (float) KNIFE_CHARGE_TICKS);
    }

    @Override
    public float getMaxStamina(ItemStack stack, Player player) {
        return getMaxChargeTime(stack, player);
    }

    @Override
    public boolean hasSpecialVisualEffects(ItemStack stack, Player player) {
        return true;
    }

    @Override
    public void onFullyCharged(ItemStack stack, Player player) {
    }
}

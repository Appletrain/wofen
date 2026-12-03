package org.agmas.wofen.client;

import io.wifi.starrailexpress.api.ChargeableItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.item.WofenShockItem;

/**
 * 震撼弹的蓄力条。
 * 蓄力上限 20 tick，与 WofenShockItem.releaseUsing 里速度公式的 clamp 上界一致。
 */
public class WofenShockCharge implements ChargeableItem {

    public static final int CHARGE_TICKS = 20;

    @Override
    public int getMaxChargeTime(ItemStack stack, Player player) {
        return CHARGE_TICKS;
    }

    @Override
    public float getChargePercentage(ItemStack stack, Player player, int ticksUsing) {
        return Math.min(1.0f, ticksUsing / (float) CHARGE_TICKS);
    }

    @Override
    public float getMaxStamina(ItemStack stack, Player player) {
        return CHARGE_TICKS;
    }

    @Override
    public boolean hasSpecialVisualEffects(ItemStack stack, Player player) {
        return true;
    }

    @Override
    public void onFullyCharged(ItemStack stack, Player player) {
    }
}

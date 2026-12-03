package org.agmas.wofen.client;

import io.wifi.starrailexpress.api.ChargeableItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.item.WofenHammerItem;

/**
 * 动力锤的蓄力条，外观沿用刀那套。
 * 时长与 WofenHammerItem.CHARGE_TICKS 对齐，松手判满的窗口也在那边。
 */
public class WofenHammerCharge implements ChargeableItem {

    @Override
    public int getMaxChargeTime(ItemStack stack, Player player) {
        return WofenHammerItem.CHARGE_TICKS;
    }

    @Override
    public float getChargePercentage(ItemStack stack, Player player, int ticksUsing) {
        return Math.min(1.0f, ticksUsing / (float) WofenHammerItem.CHARGE_TICKS);
    }

    @Override
    public float getMaxStamina(ItemStack stack, Player player) {
        return WofenHammerItem.CHARGE_TICKS;
    }

    @Override
    public boolean hasSpecialVisualEffects(ItemStack stack, Player player) {
        return true;
    }

    @Override
    public void onFullyCharged(ItemStack stack, Player player) {
    }
}

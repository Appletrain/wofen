package org.agmas.wofen.client;

import io.wifi.starrailexpress.contract.combat.ItemCooldownModifierApi;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.agmas.wofen.Wofen;

/**
 * 商店里买到的疯魔武器，浮窗上补一行「冷却中：Ns」。
 *
 * 原版那行绿字（TMMItemTooltips.addCooldownText）只在物品自己是冷却载体时才出现，
 * 而疯魔冷却挂在 PSYCHO_MODE 图标上、图标从不进背包，所以武器身上永远看不到。
 *
 * 冷却剩余时间由公共接口直接返回。
 * 同僚惩罚冷却只有 400 tick，用 5500 当分母去乘比例会把 20 秒显示成 275 秒。
 */
@Environment(EnvType.CLIENT)
public final class WofenTooltip {

    private WofenTooltip() {
    }

    public static void init() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (stack.getItem() != Wofen.WOFEN_SABRE && stack.getItem() != Wofen.WOFEN_HAMMER) {
                return;
            }
            var player = Minecraft.getInstance().player;
            if (player == null) {
                return;
            }
            int remain = ItemCooldownModifierApi.remainingTicks(
                    player, io.wifi.starrailexpress.index.TMMItems.PSYCHO_MODE);
            if (remain <= 0) {
                return;
            }
            int seconds = (int) Math.ceil(remain / 20.0);
            lines.add(Component.translatable("tip.cooldown", Component.literal(seconds + "s"))
                    .withStyle(ChatFormatting.RED));
        });
    }
}

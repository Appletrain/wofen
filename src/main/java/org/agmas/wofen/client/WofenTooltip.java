package org.agmas.wofen.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.mixin.client.CooldownAccessor;
import org.agmas.wofen.mixin.client.CooldownInstanceAccessor;

/**
 * 商店里买到的疯魔武器，浮窗上补一行「冷却中：Ns」。
 *
 * 原版那行绿字（TMMItemTooltips.addCooldownText）只在物品自己是冷却载体时才出现，
 * 而疯魔冷却挂在 PSYCHO_MODE 图标上、图标从不进背包，所以武器身上永远看不到。
 *
 * 剩余时间必须读 endTime - tickCount：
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
            var cds = player.getCooldowns();
            if (!cds.isOnCooldown(io.wifi.starrailexpress.index.TMMItems.PSYCHO_MODE)) {
                return;
            }
            int remain = remainingTicks(cds);
            if (remain <= 0) {
                return;
            }
            int seconds = (int) Math.ceil(remain / 20.0);
            lines.add(Component.translatable("tip.cooldown", Component.literal(seconds + "s"))
                    .withStyle(ChatFormatting.RED));
        });
    }

    /** 直接取 endTime - tickCount；取不到就回落成 0，宁可不出那行也不出错数 */
    private static int remainingTicks(net.minecraft.world.item.ItemCooldowns cds) {
        CooldownAccessor acc = (CooldownAccessor) (Object) cds;
        Object inst = acc.wofen$cooldowns().get(io.wifi.starrailexpress.index.TMMItems.PSYCHO_MODE);
        if (inst == null) {
            return 0;
        }
        int end = ((CooldownInstanceAccessor) inst).wofen$endTime();
        return Math.max(0, end - acc.wofen$tickCount());
    }
}

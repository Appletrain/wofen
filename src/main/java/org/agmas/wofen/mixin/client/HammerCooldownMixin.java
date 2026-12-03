package org.agmas.wofen.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.client.HammerPryClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 动力锤的物品格遮罩。
 *
 * 只截绘制物品那一次读取（GuiGraphics.renderItem 内部问冷却比例），
 * 不截 ItemCooldowns 本身——原版 isOnCooldown 就是拿这个方法跟 0 比，
 * 拦在冷却层会把右键使用一起拦死。
 *
 * 注解值一律写 intermediary：本工程不产 refmap，写可读名解析不到会直接崩启动。
 */
@Mixin(GuiGraphics.class)
public class HammerCooldownMixin {

    @WrapOperation(
            method = "method_51432(Lnet/minecraft/class_327;Lnet/minecraft/class_1799;IILjava/lang/String;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/class_1796;method_7905(Lnet/minecraft/class_1792;F)F"))
    private float wofen$hammerCooldownPercent(ItemCooldowns instance, Item item, float partialTicks,
                                              Operation<Float> original) {
        float pct = HammerPryClient.remainingPercent();
        if (item == Wofen.WOFEN_HAMMER && pct > 0.0f) return pct;
        return original.call(instance, item, partialTicks);
    }
}

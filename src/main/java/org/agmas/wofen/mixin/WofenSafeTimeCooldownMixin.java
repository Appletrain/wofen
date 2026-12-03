package org.agmas.wofen.mixin;

import io.wifi.starrailexpress.game.GameUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import org.agmas.wofen.Wofen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 开局安全期冷却：SRE 的 GameUtils.addItemCooldowns 只收 starrailexpress / stupidexpress /
 * noellesroles 三个命名空间 + GUNS 标签 + 硬编码表，wofen 一件都不在内。
 *
 * 注入点选在 {@code cooldownItems.forEach} 之前：懒建已经跑完（那时列表非空），
 * 自己的物品赶得上这一轮的遍历。不能注 HEAD —— HEAD 时列表还是空的，一 add 就
 * 让 SRE 的 isEmpty 判据失效，原版那一整批物品反而全进不来。
 */
@Mixin(GameUtils.class)
public class WofenSafeTimeCooldownMixin {

    private static final Item[] WOFEN_COOLDOWN_ITEMS = {
            Wofen.WOFEN_SABRE, Wofen.WOFEN_HAMMER, Wofen.WOFEN_BULLET,
            Wofen.WOFEN_DAGGER, Wofen.WOFEN_GRENADE, Wofen.WOFEN_SNIPER
    };

    @Inject(method = "addItemCooldowns",
            at = @At(value = "INVOKE", target = "Ljava/util/ArrayList;forEach(Ljava/util/function/Consumer;)V"))
    private static void wofen$addSafeTimeItems(ServerLevel level, int ticks, CallbackInfo ci) {
        for (Item it : WOFEN_COOLDOWN_ITEMS) {
            if (!GameUtils.cooldownItems.contains(it)) {
                GameUtils.cooldownItems.add(it);
            }
        }
    }
}

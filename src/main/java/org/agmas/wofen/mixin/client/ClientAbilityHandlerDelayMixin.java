package org.agmas.wofen.mixin.client;

import net.minecraft.client.Minecraft;
import org.agmas.noellesroles.client.ClientAbilityHandler;
import org.agmas.wofen.client.WofenInputDelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 统一技能键延迟。handler 是技能输入唯一入口；活动期拦下，
 * 一秒后原样重放（那时已过活动期，不会再排队）。
 */
@Mixin(ClientAbilityHandler.class)
public class ClientAbilityHandlerDelayMixin {

    @Inject(method = "handler(Lnet/minecraft/client/Minecraft;)V", at = @At("HEAD"), cancellable = true)
    private static void wofen$delaySkill(Minecraft client, CallbackInfo ci) {
        if (WofenInputDelay.deferAction(() -> ClientAbilityHandler.handler(client))) {
            ci.cancel();
        }
    }
}

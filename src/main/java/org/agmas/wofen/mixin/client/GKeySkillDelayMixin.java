package org.agmas.wofen.mixin.client;

import net.minecraft.client.Minecraft;
import org.agmas.noellesroles.client.RicesRoleRhapsodyClient;
import org.agmas.wofen.client.WofenInputDelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * G 键那一套技能的延迟。字节码确认 GKeyRoleSkill.trigger 的调用点只有
 * RicesRoleRhapsodyClient.onAbilityKeyPressed 一处，拦这里即覆盖全部。
 */
@Mixin(RicesRoleRhapsodyClient.class)
public class GKeySkillDelayMixin {

    @Inject(method = "onAbilityKeyPressed(Lnet/minecraft/client/Minecraft;)Z",
            at = @At("HEAD"), cancellable = true)
    private static void wofen$delayGKey(Minecraft client, CallbackInfoReturnable<Boolean> cir) {
        if (WofenInputDelay.deferAction(() -> RicesRoleRhapsodyClient.onAbilityKeyPressed(client))) {
            cir.setReturnValue(false);
        }
    }
}

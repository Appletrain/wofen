package org.agmas.wofen.mixin.client;

import net.minecraft.client.player.Input;
import net.minecraft.client.player.KeyboardInput;
import org.agmas.wofen.client.WofenInputDelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 移动与蹲跳的唯一写入口是 KeyboardInput.tick，原版每 tick 从键位重算一遍。
 * 在末尾替换字段值，下游取 getMoveVector 的地方全吃延迟值，一处不用再拦。
 */
@Mixin(KeyboardInput.class)
public class KeyboardInputTickMixin {

    @Inject(method = "tick(ZF)V", at = @At("TAIL"))
    private void wofen$delayMovement(boolean forward, float strafe, CallbackInfo ci) {
        WofenInputDelay.pushAndApply((Input) (Object) this);
    }
}

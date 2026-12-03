package org.agmas.wofen.mixin.client;

import net.minecraft.client.MouseHandler;
import org.agmas.wofen.client.WofenInputDelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 视角延迟的注入点。
 *
 * 字节码事实：handleAccumulatedMovement 偏移 282 传给 turnPlayer(D) 的那个 double
 * 是 lastHandleMovementTime 的差值（本帧经过时间），不是鼠标位移；位移在 turnPlayer
 * 内部从 accumulatedDX / accumulatedDY 两个字段读。所以改调用实参改的一直是时间。
 *
 * 正确做法：在 handleAccumulatedMovement 入口把这两个字段换成 1 秒前那一帧。
 * 原版在这个方法末尾（偏移 287 之后）会把它们清零，不必我们自己清。
 */
@Mixin(MouseHandler.class)
public class MouseHandlerMoveArgsMixin {

    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    @Inject(method = "handleAccumulatedMovement()V", at = @At("HEAD"))
    private void wofen$delayLook(CallbackInfo ci) {
        double[] delayed = WofenInputDelay.transformMouseDelta(this.accumulatedDX, this.accumulatedDY);
        if (delayed != null) {
            this.accumulatedDX = delayed[0];
            this.accumulatedDY = delayed[1];
        }
    }
}

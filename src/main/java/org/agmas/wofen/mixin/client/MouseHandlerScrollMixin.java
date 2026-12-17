package org.agmas.wofen.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.agmas.wofen.client.WofenPsychoGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 滚轮换槽的唯一入口是 MouseHandler.onScroll（滚轮量在这里累加进
 * accumulatedScrollX/Y，之后才换算成槽位）。疯魔时在入口整段 cancel，
 * 既不累加也不换槽，不用每 tick 抢回槽位。
 * 打开界面时不拦，滚轮留给 GUI。
 */
@Mixin(MouseHandler.class)
public class MouseHandlerScrollMixin {

    @Inject(method = "method_1598(JDD)V", at = @At("HEAD"), cancellable = true)
    private void wofen$lockScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;
        if (WofenPsychoGuard.locksHotbar(mc)) ci.cancel();
    }
}

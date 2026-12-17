package org.agmas.wofen.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.agmas.wofen.client.WofenPsychoGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 数字键换槽在 Minecraft.handleKeybinds 里：遍历 options.hotbarKeys[i] 调
 * KeyMapping.isDown（class_304.method_1436），命中的那个点在该方法全部 16 次
 * isDown 调用里是 ordinal=2 —— 按声明序数，不是按行数。
 * 这里只把这一次调用的返回值改成 false：那个 i 的换槽分支就不进了。
 */
@Mixin(Minecraft.class)
public class MinecraftHotbarKeyMixin {

    @WrapOperation(
            method = "method_1508()V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/class_304;method_1436()Z",
                    ordinal = 2))
    private boolean wofen$lockHotbarKey(KeyMapping key, Operation<Boolean> original) {
        Minecraft mc = (Minecraft) (Object) this;
        if (WofenPsychoGuard.locksHotbar(mc)) return false;
        return original.call(key);
    }
}

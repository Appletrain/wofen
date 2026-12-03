package org.agmas.wofen.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.agmas.wofen.logic.AssaultHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 原版 LivingEntity#updateFallFlying 每 tick 把 flag 7 写回成「主手是鞘翅」的结果。
 * 飞扑时手上是刀或空手，所以设了 flag 7 也撑不过一 tick，客户端永远进不了滑翔渲染分支。
 * 这里只在飞扑窗口内整段跳过，其余时刻原样放行。
 * 写回段本身有 isClientSide 门禁，客户端不受影响，所以这里也只拦服务端。
 */
@Mixin(LivingEntity.class)
public class FallFlyingLockMixin {

    @Inject(method = "updateFallFlying", at = @At("HEAD"), cancellable = true)
    private void wofen$skipReset(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide()) return;
        if (AssaultHandler.isLeaping(self.getUUID())) {
            ci.cancel();
        }
    }
}

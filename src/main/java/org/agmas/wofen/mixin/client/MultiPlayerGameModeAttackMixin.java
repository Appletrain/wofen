package org.agmas.wofen.mixin.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.agmas.wofen.client.WofenInputDelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 攻击输入延迟。attack 是左键单击的唯一进路，活动期整段拦下并排进动作队列，
 * 一秒后由 WofenInputDelay.tickActions 原样重放（届时已过活动期，不会二次排队）。
 */
@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeAttackMixin {

    @Inject(method = "attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"), cancellable = true)
    private void wofen$delayAttack(Player player, Entity target, CallbackInfo ci) {
        MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
        if (WofenInputDelay.deferAction(() -> self.attack(player, target))) {
            ci.cancel();
        }
    }
}

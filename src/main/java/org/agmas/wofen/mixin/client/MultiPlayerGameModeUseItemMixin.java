package org.agmas.wofen.mixin.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.agmas.wofen.client.WofenInputDelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 物品使用（右键空气/使用物品）延迟。 */
@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeUseItemMixin {

    @Inject(method = "useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"), cancellable = true)
    private void wofen$delayUseItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
        if (WofenInputDelay.deferAction(() -> self.useItem(player, hand))) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}

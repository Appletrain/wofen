package org.agmas.wofen.mixin.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.agmas.wofen.client.WofenInputDelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 右键方块延迟。 */
@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeUseItemOnMixin {

    @Inject(method = "useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"), cancellable = true)
    private void wofen$delayUseItemOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                      CallbackInfoReturnable<InteractionResult> cir) {
        MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
        if (WofenInputDelay.deferAction(() -> self.useItemOn(player, hand, hit))) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}

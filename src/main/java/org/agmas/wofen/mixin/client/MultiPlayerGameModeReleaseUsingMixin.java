package org.agmas.wofen.mixin.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import org.agmas.wofen.client.WofenInputDelay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 长按松手延迟（弓、蓄力类物品）。 */
@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeReleaseUsingMixin {

    @Inject(method = "releaseUsingItem(Lnet/minecraft/world/entity/player/Player;)V",
            at = @At("HEAD"), cancellable = true)
    private void wofen$delayReleaseUsing(Player player, CallbackInfo ci) {
        MultiPlayerGameMode self = (MultiPlayerGameMode) (Object) this;
        if (WofenInputDelay.deferAction(() -> self.releaseUsingItem(player))) {
            ci.cancel();
        }
    }
}

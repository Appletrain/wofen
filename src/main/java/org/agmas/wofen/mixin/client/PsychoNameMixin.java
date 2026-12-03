package org.agmas.wofen.mixin.client;

import io.wifi.starrailexpress.client.StatusInit;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.agmas.wofen.Wofen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 只改沃芬自己：拿到顺手那把武器就换名字，其它情况保持原样。 */
@Mixin(StatusInit.class)
public class PsychoNameMixin {
    @Inject(method = "getStatusBar", at = @At("RETURN"), cancellable = true)
    private static void wofen$renamePsycho(String id, CallbackInfoReturnable<StatusInit.StatusBar> cir) {
        if (!"Psycho".equals(id)) return;
        StatusInit.StatusBar bar = cir.getReturnValue();
        if (bar == null) return;
        Player p = Minecraft.getInstance().player;
        if (p == null) return;
        String name = null;
        if (wofen$has(p, Wofen.WOFEN_SABRE)) name = "\u00a76\u5145\u80fd\uff1a\u592a\u5200";
        else if (wofen$has(p, Wofen.WOFEN_HAMMER)) name = "\u00a76\u5145\u80fd\uff1a\u52a8\u529b\u9524";
        if (name == null) return;
        cir.setReturnValue(new StatusInit.StatusBar("Psycho", name, bar.progressSupplier()));
    }

    private static boolean wofen$has(Player p, Item item) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            if (p.getInventory().getItem(i).is(item)) return true;
        }
        return false;
    }
}

package org.agmas.wofen.mixin;

import io.wifi.starrailexpress.network.original.KnifeStabPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.item.ItemCooldowns;
import org.agmas.wofen.Wofen;
import io.wifi.starrailexpress.index.TMMItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 军刀捅人的冷却。
 *
 * 两件事缺一不可：
 * 1. 接收器全段没有冷却判定，只有距离 3.0、耐久模式与角色钩子，冷却中照样能捅死人。
 *    所以在 HEAD 加一道门，冷却中直接 cancel。
 * 2. 原版接收器把冷却无条件写在 TMMItems.KNIFE 上，军刀是独立物品吃不到，
 *    所以在 TAIL 给军刀自己补一份。
 *
 * 时长固定 30 秒，不读 GameConstants.ITEM_COOLDOWNS——那张表开局会被 clear 后重灌，
 * 第三方物品查出来是 null。
 */
@Mixin(KnifeStabPayload.Receiver.class)
public class KnifeStabCooldownMixin {

    /** 军刀捅人冷却：30 秒。 */
    private static final int DAGGER_COOLDOWN_TICKS = 600;

    @Inject(method = "receive(Lio/wifi/starrailexpress/network/original/KnifeStabPayload;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
            at = @At("HEAD"), cancellable = true)
    private void wofen$blockOnCooldown(KnifeStabPayload payload, ServerPlayNetworking.Context ctx, CallbackInfo ci) {
        var player = ctx.player();
        if (player == null) return;
        if (!player.getMainHandItem().is(Wofen.WOFEN_DAGGER)) return;
        if (player.getCooldowns().isOnCooldown(Wofen.WOFEN_DAGGER)) ci.cancel();
    }

    @Inject(method = "receive(Lio/wifi/starrailexpress/network/original/KnifeStabPayload;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
            at = @At("TAIL"))
    private void wofen$daggerCooldown(KnifeStabPayload payload, ServerPlayNetworking.Context ctx, CallbackInfo ci) {
        var player = ctx.player();
        if (player == null || player.isCreative() || player.isSpectator()) return;
        if (!player.getMainHandItem().is(Wofen.WOFEN_DAGGER)) return;
        ItemCooldowns cd = player.getCooldowns();
        if (cd != null) cd.addCooldown(Wofen.WOFEN_DAGGER, DAGGER_COOLDOWN_TICKS);
    }

    /**
     * 5.0 的接收器多了一道武器门：主手不是 KnifeItem 也不是 TMMItems.KNIFE 就直接 return。
     * 军刀不能继承 KnifeItem（会被 SRE 的模型加载插件整份接管，GeckoLib 渲染器进不来），
     * 所以把方法体里唯一那次 stack.is(KNIFE) 改成对军刀也返 true。
     */
    @Redirect(method = "receive(Lio/wifi/starrailexpress/network/original/KnifeStabPayload;Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking$Context;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean wofen$allowDaggerStab(ItemStack stack, Item item) {
        if (stack.is(Wofen.WOFEN_DAGGER) && item == TMMItems.KNIFE) return true;
        return stack.is(item);
    }
}

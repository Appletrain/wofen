package org.agmas.wofen.mixin.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.agmas.wofen.client.WofenAimTarget;
import org.agmas.wofen.item.WofenSniperItem;
import org.agmas.wofen.network.SniperBulletPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 举枪状态下左键 = 开枪，挥拳动作保留（不取消原版攻击）。
 *
 * 三个判据：左键按下 + 举枪中 + 背包里有子弹，缺一不发。
 * 命中目标在客户端算，服务端只收 ID 复核距离 —— 天然穿墙。
 * 客户端不拦冷却，冷却统一由服务端管，避免两边口径不一致。
 */
@Mixin(MouseHandler.class)
public class SniperFireMixin {

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void wofen$onPress(long window, int button, int action, int modifiers, CallbackInfo ci) {
        if (button != 0 || action != 1) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof WofenSniperItem)) return;

        boolean aiming = player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND;
        boolean cd = player.getCooldowns().isOnCooldown(stack.getItem());
        int ammo = WofenSniperItem.countBullet(player);
        if (!aiming) return;
        if (ammo <= 0) return;

        try {
            int targetId = -1;
            EntityHitResult hit = WofenAimTarget.find(player, WofenSniperItem.RANGE);
            if (hit != null && hit.getEntity() instanceof Player t) targetId = t.getId();
            boolean can = ClientPlayNetworking.canSend(SniperBulletPayload.TYPE);
            ClientPlayNetworking.send(new SniperBulletPayload(targetId));
        } catch (Throwable t) {
            org.agmas.wofen.client.WofenClient.LOGGER.error("[wofen] fire failed", t);
        }
    }
}

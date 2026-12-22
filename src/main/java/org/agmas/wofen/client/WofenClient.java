package org.agmas.wofen.client;

import com.habitrain.core.api.client.input.ClientInputLockApi;
import com.habitrain.lottery.api.skin.client.CustomSkinRenderPipeline;
import io.wifi.starrailexpress.contract.client.AbilityKeyEvents;
import io.wifi.starrailexpress.contract.client.RoleViewEvents;
import io.wifi.starrailexpress.client.StatusInit;
import io.wifi.starrailexpress.api.RoleSkill;
import io.wifi.starrailexpress.cca.SREAbilityPlayerComponent;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import org.agmas.noellesroles.client.hud.UnifiedSkillHud;
import org.agmas.wofen.game.roles.killer.WofenRole;
import org.agmas.wofen.item.WofenSniperItem;
import org.agmas.wofen.network.SniperBulletPayload;
import org.agmas.wofen.pifu.knife.client.McsKnifeAssets;
import org.agmas.wofen.pifu.knife.client.McsKnifeRenderer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import io.wifi.starrailexpress.api.ChargeableItemRegistry;
import io.wifi.starrailexpress.api.registry.RoleClientBootstrap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import org.agmas.wofen.Wofen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WofenClient implements RoleClientBootstrap.Initializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Wofen-Client");

    @Override
    public void onInitializeClient() {
        if (Wofen.WOFEN_SHOCK_ENTITY != null) {
            EntityRendererRegistry.register(Wofen.WOFEN_SHOCK_ENTITY, ThrownItemRenderer::new);
        }
        ChargeableItemRegistry.register(Wofen.WOFEN_DAGGER, new WofenAssaultCharge());
        ChargeableItemRegistry.register(Wofen.WOFEN_HAMMER, new WofenHammerCharge());
        ChargeableItemRegistry.register(Wofen.WOFEN_GRENADE, new WofenShockCharge());
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> client.execute(() -> {
                    if (client.getConnection() == null || client.getConnection() == handler) {
                        org.agmas.wofen.pifu.knife.client.McsKnifeRenderer.resetSession();
                    }
                }));
        WofenAssaultCharge.init();
        WofenAimHud.init();
        SniperAimNotify.init();
        WofenFirstPersonLock.init();
        HammerPryClient.init();
        WofenInputDelay.init();
        registerInput();
        registerHud();
        registerSabreRenderer();
        WofenTooltip.init();
        LOGGER.info("Wofen client ready");
    }

    private static void registerInput() {
        ClientInputLockApi.registerDelay(WofenInputDelay::deferAction,
                WofenInputDelay::transformMouseDelta, WofenInputDelay::pushAndApply);
        AbilityKeyEvents.DEFER.register(WofenInputDelay::deferAction);
        ClientInputLockApi.registerInputLock(Wofen.id("psycho"), player ->
                WofenPsychoGuard.locksHotbar(Minecraft.getInstance()) ? ClientInputLockApi.LOCK_HOTBAR_SWITCH : 0);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            var player = client.player;
            if (player != null && player.getMainHandItem().is(Wofen.WOFEN_SNIPER) && client.options.keyUse.isDown()) {
                player.yBodyRot = Mth.wrapDegrees(player.getYRot() + 50f);
            }
        });
        ClientInputLockApi.MOUSE_BUTTON.register((player, button, action, modifiers) -> {
            if (button != 0 || action != 1 || Minecraft.getInstance().screen != null
                    || !player.getMainHandItem().is(Wofen.WOFEN_SNIPER) || !player.isUsingItem()
                    || player.getUsedItemHand() != InteractionHand.MAIN_HAND || WofenSniperItem.countBullet(player) <= 0
                    || !ClientPlayNetworking.canSend(SniperBulletPayload.TYPE)) return false;
            var hit = WofenAimTarget.find(player, WofenSniperItem.RANGE);
            int id = hit != null && hit.getEntity() instanceof Player target ? target.getId() : -1;
            ClientPlayNetworking.send(new SniperBulletPayload(id));
            return false;
        });
    }

    private static void registerHud() {
        RoleViewEvents.registerCooldownDisplay((item, current) -> {
            if (item != Wofen.WOFEN_HAMMER) return current;
            float remaining = HammerPryClient.remainingPercent();
            return remaining > 0f ? remaining : current;
        });
        StatusInit.registerFormatter(bar -> {
            var player = Minecraft.getInstance().player;
            if (player == null || !"Psycho".equals(bar.id())) return bar;
            var inventory = player.getInventory();
            String name = inventory.hasAnyMatching(stack -> stack.is(Wofen.WOFEN_SABRE)) ? "§6充能：太刀"
                    : inventory.hasAnyMatching(stack -> stack.is(Wofen.WOFEN_HAMMER)) ? "§6充能：动力锤" : null;
            return name == null ? bar : new StatusInit.StatusBar(bar.id(), name, bar.progressSupplier());
        });
        UnifiedSkillHud.registerSkillFilter((id, visible) -> {
            var player = Minecraft.getInstance().player;
            if (player == null || !SREGameWorldComponent.KEY.get(player.level()).isRole(player, WofenRole.WOFEN)) return visible;
            var skills = RoleSkill.getSelectableDefinitions(WofenRole.WOFEN);
            if (skills.isEmpty()) return visible;
            int selected = Math.floorMod(SREAbilityPlayerComponent.KEY.get(player).getSelectedSkill(), skills.size());
            return skills.get(selected).id().equals(id);
        });
    }

    private static boolean loggedRenderFailure;

    private static boolean renderSabre(java.util.function.BooleanSupplier render) {
        try {
            return render.getAsBoolean();
        } catch (RuntimeException | LinkageError error) {
            if (!loggedRenderFailure) LOGGER.error("Wofen sabre rendering failed", error);
            loggedRenderFailure = true;
            return false;
        }
    }

    private static void registerSabreRenderer() {
        CustomSkinRenderPipeline.HOLDER.register((holder, stack, draw) -> {
            if (McsKnifeAssets.skinIdOf(stack) == null) {
                draw.run();
                return;
            }
            McsKnifeRenderer.setAnimator(holder);
            try {
                draw.run();
            } finally {
                McsKnifeRenderer.setAnimator(null);
            }
        });
        CustomSkinRenderPipeline.ITEM.register((renderer, stack, context, left, poses, buffers, light, overlay, model) ->
                McsKnifeAssets.skinIdOf(stack) != null && renderSabre(() ->
                        McsKnifeRenderer.renderWorld(stack, context, poses, light, overlay)));
        CustomSkinRenderPipeline.HAND.register((player, partial, pitch, hand, swing, stack, equip, poses, buffers, light) -> {
            var main = player.getMainHandItem();
            if (McsKnifeAssets.skinIdOf(main) == null) return false;
            return hand == InteractionHand.MAIN_HAND
                    ? renderSabre(() -> McsKnifeRenderer.renderFirstPerson(main, poses, light, partial)) : stack.isEmpty();
        });
        CustomSkinRenderPipeline.HIDE_ARM.register(holder -> holder != null
                && McsKnifeAssets.skinIdOf(holder.getMainHandItem()) != null
                && renderSabre(() -> McsKnifeAssets.entryOf(holder.getMainHandItem()) != null));
    }
}

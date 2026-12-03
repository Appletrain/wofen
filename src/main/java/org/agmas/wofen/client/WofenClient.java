package org.agmas.wofen.client;

import io.wifi.starrailexpress.api.ChargeableItemRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import org.agmas.wofen.Wofen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WofenClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("Wofen-Client");

    @Override
    public void onInitializeClient() {
        if (Wofen.WOFEN_SHOCK_ENTITY != null) {
            EntityRendererRegistry.register(Wofen.WOFEN_SHOCK_ENTITY, ThrownItemRenderer::new);
        }
        ChargeableItemRegistry.register(Wofen.WOFEN_DAGGER, new WofenAssaultCharge());
        ChargeableItemRegistry.register(Wofen.WOFEN_HAMMER, new WofenHammerCharge());
        ChargeableItemRegistry.register(Wofen.WOFEN_GRENADE, new WofenShockCharge());
        WofenAssaultCharge.init();
        WofenPsychoLock.init();
        WofenAimHud.init();
        SniperAimNotify.init();
        WofenFirstPersonLock.init();
        HammerPryClient.init();
        WofenInputDelay.init();
        WofenTooltip.init();
        LOGGER.info("Wofen client ready");
    }
}

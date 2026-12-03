package org.agmas.wofen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.item.WofenKnifeItem;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** 短刀专用渲染器。物品栏用 slot 贴图，其余上下文仍用 3D 模型。 */
public class WofenKnifeRenderer extends GeoItemRenderer<WofenKnifeItem> {

    public WofenKnifeRenderer(WofenKnifeItem item) {
        super(new DefaultedItemGeoModel<WofenKnifeItem>(item.modelPath()));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack poseStack,
                             MultiBufferSource bufferSource, int light, int overlay) {
        if (ctx == ItemDisplayContext.GUI && stack.getItem() instanceof WofenKnifeItem item) {
            WofenRenderer.drawSlot(poseStack, bufferSource, item.slotTexture(), light, overlay);
            return;
        }
        super.renderByItem(stack, ctx, poseStack, bufferSource, light, overlay);
    }
}

package org.agmas.wofen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.item.WofenItem;
import org.joml.Matrix4f;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/** 通用 GeckoLib 物品渲染器。物品栏画 slot 平面图，其余上下文走 3D 模型。 */
public class WofenRenderer extends GeoItemRenderer<WofenItem> {

    public WofenRenderer(WofenItem item) {
        super(new DefaultedItemGeoModel<WofenItem>(item.modelPath()));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack poseStack,
                             MultiBufferSource bufferSource, int light, int overlay) {
        if (ctx == ItemDisplayContext.GUI && stack.getItem() instanceof WofenItem item) {
            drawSlot(poseStack, bufferSource, item.slotTexture(), light, overlay);
            return;
        }
        super.renderByItem(stack, ctx, poseStack, bufferSource, light, overlay);
    }

    /**
     * 原版 class_918.method_23179 在调 BEWLR 之前已经 translate(-0.5,-0.5,-0.5)，
     * 也就是说进到这里时画 0..1 才会落进 -0.5..0.5 那一格。画 -0.5..0.5 会整体偏出格子。
     */
    static void drawSlot(PoseStack poseStack, MultiBufferSource buffer, ResourceLocation tex,
                         int light, int overlay) {
        // RenderType.entityCutout 直接拿这个 ResourceLocation 当纹理键，不补 textures/ 与 .png
        ResourceLocation full = ResourceLocation.fromNamespaceAndPath(
                tex.getNamespace(), "textures/" + tex.getPath() + ".png");
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(full));
        Matrix4f m = poseStack.last().pose();
        vc.addVertex(m, 0.0f, 1.0f, 0.0f).setColor(255, 255, 255, 255).setUv(0.0f, 0.0f).setOverlay(overlay).setLight(light).setNormal(0.0f, 0.0f, 1.0f);
        vc.addVertex(m, 1.0f, 1.0f, 0.0f).setColor(255, 255, 255, 255).setUv(1.0f, 0.0f).setOverlay(overlay).setLight(light).setNormal(0.0f, 0.0f, 1.0f);
        vc.addVertex(m, 1.0f, 0.0f, 0.0f).setColor(255, 255, 255, 255).setUv(1.0f, 1.0f).setOverlay(overlay).setLight(light).setNormal(0.0f, 0.0f, 1.0f);
        vc.addVertex(m, 0.0f, 0.0f, 0.0f).setColor(255, 255, 255, 255).setUv(0.0f, 1.0f).setOverlay(overlay).setLight(light).setNormal(0.0f, 0.0f, 1.0f);
    }
}

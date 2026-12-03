package org.agmas.wofen.item;

import java.util.function.Consumer;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.agmas.wofen.client.WofenRenderer;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.instance.SingletonAnimatableInstanceCache;

/** 通用 GeckoLib 物品。模型路径由构造时传入，不写动画控制器。 */
public class WofenItem extends Item implements GeoItem, WofenGeo {

    private final AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);
    private final ResourceLocation modelPath;
    private GeoRenderProvider renderProvider;

    public WofenItem(Properties properties, ResourceLocation modelPath) {
        super(properties);
        this.modelPath = modelPath;
    }

    @Override
    public ResourceLocation modelPath() {
        return modelPath;
    }


    /** 物品栏 2D 图标，与主贴图同名加 _slot 后缀。 */
    public ResourceLocation slotTexture() {
        String name = modelPath.getPath();
        int slash = name.lastIndexOf('/');
        if (slash >= 0) name = name.substring(slash + 1);
        return ResourceLocation.fromNamespaceAndPath(modelPath.getNamespace(), "item/" + name + "_slot");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(getRenderProvider());
    }

    @Override
    public GeoRenderProvider getRenderProvider() {
        if (renderProvider == null) {
            renderProvider = new GeoRenderProvider() {
                private WofenRenderer renderer;

                @Override
                public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                    if (renderer == null) {
                        renderer = new WofenRenderer(WofenItem.this);
                    }
                    return renderer;
                }
            };
        }
        return renderProvider;
    }
}

package org.agmas.wofen.item;

import net.minecraft.resources.ResourceLocation;

/** GeckoLib 模型路径的唯一来源。Wofen 全部物品都实现它，渲染器泛型只认这个接口。 */
public interface WofenGeo {
    ResourceLocation modelPath();
}

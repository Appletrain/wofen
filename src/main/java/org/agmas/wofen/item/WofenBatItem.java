package org.agmas.wofen.item;

import io.wifi.starrailexpress.content.item.api.SREItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** 太刀、动力锤、狙击枪。实现 HeldLikeBat，第三人称用棒球棒持握姿势。 */
public class WofenBatItem extends WofenItem implements SREItemProperties.HeldLikeBat {

    public WofenBatItem(Item.Properties properties, ResourceLocation modelPath) {
        super(properties, modelPath);
    }
}

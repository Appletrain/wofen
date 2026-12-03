package org.agmas.wofen.mixin.client;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/**
 * 读原版冷却表的真实剩余 tick。
 *
 * 为什么不能只靠 getCooldownPercent 反推：
 * 它返的是 (endTime - tickCount) / (endTime - startTime) 的比例，
 * 分母因冷却来源不同而不同——自己买疯魔是 5500 tick，被同僚全局惩罚只有 400 tick。
 * 拿 5500 当分母去乘，20 秒会被显示成 275 秒。
 * 这里直接取 endTime 与 tickCount 两个字段，剩余量是确定的。
 */
@Mixin(ItemCooldowns.class)
public interface CooldownAccessor {

    @Accessor("cooldowns")
    Map<Item, Object> wofen$cooldowns();

    @Accessor("tickCount")
    int wofen$tickCount();

}

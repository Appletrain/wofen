package org.agmas.wofen.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * CooldownInstance 是 ItemCooldowns 的私有嵌套类，没法直接用类型引用，
 * 所以走 targets 字符串，使用处从 Map 里取出来再 cast 成这个接口。
 */
@Mixin(targets = "net.minecraft.world.item.ItemCooldowns$CooldownInstance")
public interface CooldownInstanceAccessor {

    @Accessor("endTime")
    int wofen$endTime();
}

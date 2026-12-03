package org.agmas.wofen.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Entity.setSharedFlag 是 protected，外部拿不到。
 * 暴露出来供突袭设 flag 7（鞘翅滑翔位），客户端靠同步值自行算 FALL_FLYING 姿态。
 */
@Mixin(Entity.class)
public interface EntitySharedFlagInvoker {

    @Invoker("setSharedFlag")
    void wofen$setSharedFlag(int index, boolean value);
}

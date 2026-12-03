package org.agmas.wofen.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * GameRenderer#getFov(Camera, float, boolean) 是 private，外部读不到当前实际视场角。
 * 疾跑 / 药水 / 视角摇晃都会改它，用 options.fov() 只是设置值，屏幕坐标换算会整体偏。
 * 注意：不能 @Accessor("fov") 读字段——那个名字解析到的不是本帧实际值（实测读出 1.0），
 * 必须直调方法让它自己算一遍。
 */
@Mixin(GameRenderer.class)
public interface GameRendererFovAccessor {
    @Invoker("getFov")
    double wofen$fov(Camera camera, float tickDelta, boolean changingFov);
}

package org.agmas.wofen.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.agmas.wofen.Wofen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 狙击枪预瞄时的身体朝向锁。
 * 原版 tickHeadTurn 每 tick 判头身差角，超过 50 度才把 yBodyRot 拽过去一次。
 * 这里在 Player#tick 末尾按住右键且手持狙击枪时，把 yBodyRot 直接定死在「视角差 50 度」，
 * 身体始终贴着最远跟随位置。只写 yBodyRot，yBodyRotO 由原版每 tick 开头同步，渲染插值照常。
 */
@Mixin(Player.class)
public class PlayerBodyYawMixin {

    private static final float WOFEN_LOCK_ANGLE = 50.0f;
    /** -1 = 与原版 tickHeadTurn 同侧；反过来只需把这个改成 +1。 */
    private static final float WOFEN_LOCK_SIGN = 1.0f;

    @Inject(method = "tick", at = @At("TAIL"))
    private void wofen$lockBodyYaw(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != self) return;
        if (!self.getMainHandItem().is(Wofen.WOFEN_SNIPER)) return;
        if (!mc.options.keyUse.isDown()) return;

        float head = Mth.wrapDegrees(self.getYRot());
        self.yBodyRot = Mth.wrapDegrees(head + WOFEN_LOCK_SIGN * WOFEN_LOCK_ANGLE);
    }
}

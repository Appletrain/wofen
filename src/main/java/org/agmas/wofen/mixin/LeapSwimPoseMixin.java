package org.agmas.wofen.mixin;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.agmas.wofen.logic.AssaultHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 飞扑那 16 tick 把姿态换成游泳。
 *
 * 注入 updatePlayerPose 的 TAIL：原版这个方法内部会把姿态算回 STANDING，
 * 只能在它算完之后再改。服务端设了 pose 会经 data tracker 同步给所有客户端，
 * 所以不需要写 client mixin。
 */
@Mixin(Player.class)
public class LeapSwimPoseMixin {

    @Inject(method = "updatePlayerPose", at = @At("TAIL"))
    private void wofen$leapSwimPose(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (AssaultHandler.isLeaping(self.getUUID())) {
            self.setPose(Pose.SWIMMING);
        }
    }
}

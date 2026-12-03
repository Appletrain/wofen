package org.agmas.wofen.mixin;

import io.wifi.starrailexpress.content.block_entity.SmallDoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.agmas.wofen.Wofen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 冒险模式下原版先问「这名玩家能不能在这一格动手」，为真就整段返回：
 * 客户端当场不发破坏包，服务端收到包后也在同一步再拦一次。
 * 动力锤撬门走的是左键，被这道门挡在前面，回调连响都不会响。
 * 这里只对「主手是动力锤、且目标是门」放行，其余一律交回原版判断，
 * 所以冒险模式挖别的方块仍然挖不动。
 */
@Mixin(Player.class)
public class HammerPryRestrictionMixin {

    @Inject(method = "blockActionRestricted", at = @At("HEAD"), cancellable = true)
    private void wofen$allowPry(Level level, BlockPos pos, GameType gameType, CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player) (Object) this;
        if (!self.getMainHandItem().is(Wofen.WOFEN_HAMMER)) return;
        if (!isDoor(level, pos)) return;
        cir.setReturnValue(false);
    }

    private static boolean isDoor(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        if (level.getBlockEntity(pos) instanceof SmallDoorBlockEntity) return true;
        if (pos.getY() <= level.getMinBuildHeight()) return false;
        BlockPos below = pos.below();
        return level.hasChunkAt(below) && level.getBlockEntity(below) instanceof SmallDoorBlockEntity;
    }
}

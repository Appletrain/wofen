package org.agmas.wofen.item;

import io.wifi.starrailexpress.index.TMMSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.entity.WofenShockEntity;

/**
 * 震撼弹。右键开始蓄力，松开投出；蓄得越久初速度越大。
 * 速度公式与 SRE 手雷一致：0.4 + 0.75 * clamp(0, min(已蓄tick, 20), 20) / 20。
 */
public class WofenShockItem extends WofenItem {

    public WofenShockItem(Properties properties, ResourceLocation modelPath) {
        super(properties, modelPath);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide() || !(entity instanceof Player player)) return;
        int used = Math.max(0, Math.min(getUseDuration(stack, entity) - timeLeft, 20));
        float speed = 0.4f + 0.75f * used / 20.0f;
        WofenShockEntity grenade = new WofenShockEntity(Wofen.WOFEN_SHOCK_ENTITY, level);
        grenade.setOwner(player);
        grenade.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
        grenade.setItem(stack.copy());
        grenade.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, speed, 1.0f);
        level.addFreshEntity(grenade);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                TMMSounds.ITEM_GRENADE_THROW, SoundSource.PLAYERS, 0.5f, 1.0f);
        stack.consume(1, player);
    }
}

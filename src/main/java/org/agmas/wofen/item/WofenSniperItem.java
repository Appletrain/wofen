package org.agmas.wofen.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceLocation;
import org.agmas.wofen.Wofen;

/**
 * 重型狙击枪。右键按住进入预瞄：不蓄力、无动画位移，仅维持 using 状态。
 * 预瞄期间客户端画倒三角，左键时发包开火，服务端复核后结算。
 *
 * 子弹走物品栏（Wofen.WOFEN_BULLET），不用枪上的弹夹。
 */
/** 持握姿势走球棒；预瞄时 UseAnim 为 NONE，朝向锁身由 PlayerBodyYawMixin 负责。 */
public class WofenSniperItem extends WofenBatItem {

    public static final int AIM_TICKS = 72000;
    /** 有效射程。与客户端 WofenAimHud.RANGE 必须一致 */
    public static final double RANGE = 20.0;
    /** 开火后冷却 20 秒，按 tick 计 */
    public static final int FIRE_COOLDOWN_TICKS = 400;

    public WofenSniperItem(Properties properties, ResourceLocation modelPath) {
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
        return AIM_TICKS;
    }

    /** 保持持枪姿势，不摆手到嘴边 */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    /** 数玩家身上有几发子弹（背包 36 格 + 副手） */
    public static int countBullet(Player player) {
        int n = 0;
        for (ItemStack s : player.getInventory().items) {
            if (s.is(Wofen.WOFEN_BULLET)) n += s.getCount();
        }
        if (player.getOffhandItem().is(Wofen.WOFEN_BULLET)) n += player.getOffhandItem().getCount();
        return n;
    }

    /** 扣一发子弹。没子弹返回 false，调用方据此放弃开火 */
    public static boolean consumeBullet(Player player) {
        for (ItemStack s : player.getInventory().items) {
            if (s.is(Wofen.WOFEN_BULLET)) {
                s.shrink(1);
                return true;
            }
        }
        ItemStack off = player.getOffhandItem();
        if (off.is(Wofen.WOFEN_BULLET)) {
            off.shrink(1);
            return true;
        }
        return false;
    }
}

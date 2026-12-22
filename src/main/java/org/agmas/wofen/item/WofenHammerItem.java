package org.agmas.wofen.item;

import io.wifi.starrailexpress.content.block.SmallDoorBlock;
import io.wifi.starrailexpress.content.block_entity.SmallDoorBlockEntity;
import io.wifi.starrailexpress.game.GameConstants;
import io.wifi.starrailexpress.game.GameUtils;
import io.wifi.starrailexpress.index.TMMSounds;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.agmas.wofen.network.HammerPryPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.agmas.wofen.Wofen;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 动力锤。
 *
 * 左键撬门：走 Fabric 的 AttackBlockCallback，不实现 SRE 的 DoorCustomOpenItem 标记——
 * 那个标记一旦实现，右键点门会被 canOpenDoor 交还给物品自己处理，等于把右键让出去。
 * 撬门动作照抄 CrowbarItem.useOn 的顺序：音效 → swing → open() → blast()。
 *
 * 右键蓄力 0.5 秒杀人：0.5 秒 = 10 tick。getUseDuration 给足 72000，
 * 判满用「已用 tick 数 >= CHARGE_TICKS」——给成 10 会被原版满即结束、按住一轮轮重开。
 * 需求原话是「右键蓄力杀人不用加冷却」，所以这里不挂冷却。
 */
/** 持握姿势走球棒（HeldLikeBat）；蓄力时 UseAnim 为 NONE，不另摆手。 */
public class WofenHammerItem extends WofenBatItem {

    public static final int PRY_COOLDOWN_TICKS = 100;
    public static final int CHARGE_TICKS = 10;
    /** 使用时长给足，不让原版在蓄满瞬间自己结束使用——否则按住右键会一轮轮重开。 */
    public static final int MAX_USE_TICKS = 72000;
    public static final double KILL_REACH = 3.0;
    /** 撬门独立计时，不占物品冷却——物品冷却会连右键蓄力一起挡住。key=UUID, value=毫秒。 */
    /** key=UUID, value=该玩家所在世界的游戏刻（level.getGameTime()）——不用系统时钟，NTP 回拨锁不死。 */
    private static final ConcurrentHashMap<java.util.UUID, Long> PRY_LAST = new ConcurrentHashMap<>();

    public WofenHammerItem(Properties properties, ResourceLocation modelPath) {
        super(properties, modelPath);
    }

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> PRY_LAST.clear());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % PRY_COOLDOWN_TICKS == 0 && !PRY_LAST.isEmpty()) {
                long now = server.overworld().getGameTime();
                PRY_LAST.values().removeIf(last -> now - last >= PRY_COOLDOWN_TICKS);
            }
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (level.isClientSide) return InteractionResult.PASS;
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            ItemStack stack = sp.getMainHandItem();
            if (!(stack.getItem() instanceof WofenHammerItem)) return InteractionResult.PASS;
            SmallDoorBlockEntity door = findDoor(level, pos);
            if (door == null) return InteractionResult.PASS;
            // 已破的门：不记冷却、不撬，直接返回。账记在失败路径上等于白点一次吃五秒。
            if (door.isBlasted()) return InteractionResult.SUCCESS;
            long now = level.getGameTime();
            Long last = PRY_LAST.get(sp.getUUID());
            if (last != null && now - last < PRY_COOLDOWN_TICKS) {
                return InteractionResult.SUCCESS;
            }
            PRY_LAST.put(sp.getUUID(), now);
            pry(sp, level, pos, door);
            return InteractionResult.SUCCESS;
        });
    }

    private static SmallDoorBlockEntity findDoor(Level level, BlockPos pos) {
        // 只认点击位置与它脚下那一格。不加 above()——否则敲一楼天花板就能撬到二楼的门。
        BlockPos[] candidates = new BlockPos[] { pos, pos.below() };
        for (BlockPos p : candidates) {
            if (level.getBlockEntity(p) instanceof SmallDoorBlockEntity door) return door;
        }
        return null;
    }

    private static void pry(ServerPlayer sp, Level level, BlockPos pos, SmallDoorBlockEntity door) {
        if (door.isBlasted()) return;
        level.playSound(null, pos, TMMSounds.ITEM_CROWBAR_PRY, SoundSource.BLOCKS, 2.5f, 1.0f);
        // 通知客户端开始画物品格遮罩——物品冷却表不占，右键蓄力不受影响。
        ServerPlayNetworking.send(sp, new HammerPryPayload());
        sp.swing(InteractionHand.MAIN_HAND, true);
        BlockPos doorPos = door.getBlockPos();
        BlockState state = level.getBlockState(doorPos);
        Block block = state.getBlock();
        if (block instanceof SmallDoorBlock smallDoor && !smallDoor.isOpen(state)) {
            smallDoor.open(state, level, door, doorPos);
        }
        door.blast();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(player.getItemInHand(hand));
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        // 蓄力音在按下右键那一刻响，跟着 0.68 秒音频一起进入蓄力过程。
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                Wofen.HAMMER_CHARGE_SOUND, SoundSource.PLAYERS, 1.0f, 1.0f);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return MAX_USE_TICKS;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide) return;
        if (!(entity instanceof ServerPlayer sp)) return;
        if (sp.isSpectator()) return;
        int used = MAX_USE_TICKS - timeLeft;
        if (used < CHARGE_TICKS) return;
        ServerPlayer target = findTarget(sp);
        if (target == null) return;
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                Wofen.HAMMER_ATTACK_SOUND, SoundSource.PLAYERS, 1.5f, 1.0f);
        GameUtils.killPlayer(target, true, sp, GameConstants.DeathReasons.BAT);
        // 球棒攻击动作：原版挥手臂挥舞
        sp.swing(InteractionHand.MAIN_HAND, true);
    }

    private static ServerPlayer findTarget(ServerPlayer sp) {
        Vec3 eye = sp.getEyePosition();
        Vec3 look = sp.getLookAngle();
        if (look.lengthSqr() < 1e-6) return null;
        Vec3 end = eye.add(look.normalize().scale(KILL_REACH));
        AABB box = new AABB(eye, end).inflate(0.6);
        ServerPlayer best = null;
        double bestDist = Double.MAX_VALUE;
        for (ServerPlayer other : sp.serverLevel().getPlayers(
                p -> p != sp && p.isAlive() && !p.isSpectator())) {
            if (!other.getBoundingBox().intersects(box)) continue;
            Optional<Vec3> hit = other.getBoundingBox().inflate(0.1).clip(eye, end);
            if (hit.isEmpty()) continue;
            double d = eye.distanceToSqr(hit.get());
            if (d < bestDist) {
                bestDist = d;
                best = other;
            }
        }
        return best;
    }
}

package org.agmas.wofen.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import io.wifi.starrailexpress.api.SRERole;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.content.item.KnifeItem;
import io.wifi.starrailexpress.content.item.api.SREItemProperties.LeftClickHurtable;
import io.wifi.starrailexpress.content.item.api.SREItemProperties.TrainWeapon;
import io.wifi.starrailexpress.index.TMMSounds;
import io.wifi.starrailexpress.network.original.KnifeStabPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.resources.ResourceLocation;
import org.agmas.wofen.client.WofenKnifeRenderer;
import java.util.function.Consumer;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

/**
 * 军刀。不再继承 SRE 的 KnifeItem——那个基类属于 SkinableItem 一族，
 * 会被 SRE 的模型加载插件整份接管，GeckoLib 渲染器永远进不来。
 * 蓄力与捅人按原版 KnifeItem 反编译结果逐条对齐，结算仍走 SRE 的 KnifeStabPayload。
 *
 * 左键：原版刀能打人是因为 PlayerEntityMixin.attack 的门放行 is(TMMItems.KNIFE)，
 * 军刀不是那个物品，靠 implements LeftClickHurtable 同样被放行，
 * onTryHurt 用默认值 PASS，流程继续走原版 Player.attack 造成普通伤害。
 */
public class WofenKnifeItem extends WofenItem implements LeftClickHurtable, TrainWeapon {

    public static final int USE_DURATION = 110;
    public static final int CHARGE_TICKS = 8;

    public WofenKnifeItem(Properties properties, ResourceLocation modelPath) {
        super(properties, modelPath);
    }

    /**
     * 必须自己覆写：父类 WofenItem 的 getRenderProvider 硬编码 new WofenRenderer，
     * 军刀不覆写就永远拿不到 WofenKnifeRenderer，物品栏 slot 贴图分支也就从未执行过。
     */
    private GeoRenderProvider knifeRenderProvider;

    @Override
    public GeoRenderProvider getRenderProvider() {
        if (knifeRenderProvider == null) {
            knifeRenderProvider = new GeoRenderProvider() {
                private WofenKnifeRenderer renderer;

                @Override
                public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                    if (renderer == null) {
                        renderer = new WofenKnifeRenderer(WofenKnifeItem.this);
                    }
                    return renderer;
                }
            };
        }
        return knifeRenderProvider;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.playSound(TMMSounds.ITEM_KNIFE_PREPARE, 1.0f, 1.0f);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity.isSpectator()) return;
        if (!(entity instanceof Player player)) return;
        if (timeLeft >= USE_DURATION - CHARGE_TICKS) return;
        if (!level.isClientSide) return;
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(level);
        SRERole role = game.getRole(player);
        if (role != null && !role.onUseKnife(player)) return;
        HitResult hit = KnifeItem.getKnifeTarget(player);
        if (hit instanceof EntityHitResult ehr) {
            Entity target = ehr.getEntity();
            ClientPlayNetworking.send(new KnifeStabPayload(target.getId()));
        }
    }
}

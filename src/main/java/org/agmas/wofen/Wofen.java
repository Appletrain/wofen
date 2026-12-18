package org.agmas.wofen;

import io.wifi.starrailexpress.contract.match.PlayerRuleEvents;
import io.wifi.starrailexpress.contract.combat.ItemCooldownModifierApi;
import io.wifi.starrailexpress.contract.combat.WeaponCombatEvents;
import io.wifi.starrailexpress.content.block_entity.SmallDoorBlockEntity;
import io.wifi.starrailexpress.game.GameUtils;
import org.agmas.wofen.logic.AssaultHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Tiers;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.agmas.wofen.network.SniperAimHandler;
import org.agmas.wofen.network.SniperAimPayload;
import org.agmas.wofen.network.SniperBulletHandler;
import org.agmas.wofen.network.SniperBulletPayload;
import org.agmas.wofen.network.HammerPryPayload;
import org.agmas.wofen.network.WofenDelayPayload;
import org.agmas.wofen.item.WofenBatItem;
import org.agmas.wofen.item.WofenSabreItem;
import org.agmas.wofen.item.WofenHammerItem;
import org.agmas.wofen.item.WofenSniperItem;
import org.agmas.wofen.item.WofenShockItem;
import org.agmas.wofen.entity.WofenShockEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.agmas.wofen.item.WofenItem;
import org.agmas.wofen.item.WofenKnifeItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Wofen implements ModInitializer {
    public static final String MOD_ID = "wofen";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Item WOFEN_SABRE = new WofenSabreItem(new Item.Properties().stacksTo(1).attributes(DiggerItem.createAttributes(Tiers.WOOD, 0.0F, -2.0F)), id("wofen_sabre"));
    public static final Item WOFEN_HAMMER = new WofenHammerItem(new Item.Properties().stacksTo(1), id("wofen_hammer"));
    public static final Item WOFEN_BULLET = new WofenItem(new Item.Properties().stacksTo(16), id("wofen_bullet"));
    public static final Item WOFEN_DAGGER = new WofenKnifeItem(new Item.Properties().stacksTo(1), id("wofen_dagger"));
    public static final Item WOFEN_GRENADE = new WofenShockItem(new Item.Properties().stacksTo(1), id("wofen_grenade"));
    public static final Item WOFEN_SNIPER = new WofenSniperItem(new Item.Properties().stacksTo(1), id("wofen_sniper"));

    /** 震撼弹实体。碰撞即爆，半径内禁移动禁转向。 */
    public static EntityType<WofenShockEntity> WOFEN_SHOCK_ENTITY;

    private static void initShockEntity() {
        WOFEN_SHOCK_ENTITY = EntityType.Builder.<WofenShockEntity>of(WofenShockEntity::new, MobCategory.MISC)
                .sized(0.25f, 0.25f)
                .clientTrackingRange(4)
                .updateInterval(10)
                .build();
        Registry.register(BuiltInRegistries.ENTITY_TYPE, id("wofen_shock"), WOFEN_SHOCK_ENTITY);
    }

    /** 预瞄滴滴声。资源在 assets/wofen/sounds/sniper_aim.ogg */
    public static final SoundEvent SNIPER_AIM_SOUND =
            SoundEvent.createVariableRangeEvent(id("sniper_aim"));

    /** 动力锤蓄力 0.68s，设计值 10 tick = 0.5s，留尾。 */
    public static final SoundEvent HAMMER_CHARGE_SOUND =
            SoundEvent.createVariableRangeEvent(id("hammer_charge"));
    /** 动力锤命中 1.64s。 */
    public static final SoundEvent HAMMER_ATTACK_SOUND =
            SoundEvent.createVariableRangeEvent(id("hammer_attack"));
    /** 太刀挥砍 0.52s。 */
    public static final SoundEvent SABRE_ATTACK_SOUND =
            SoundEvent.createVariableRangeEvent(id("sabre_attack"));
    /** 狙击枪射击 3.16s，替换 SRE 自带那条。 */
    public static final SoundEvent SNIPER_SHOOT_SOUND =
            SoundEvent.createVariableRangeEvent(id("sniper_shoot"));
    /** 震撼弹引爆 1.15s。 */
    public static final SoundEvent SHOCK_SOUND =
            SoundEvent.createVariableRangeEvent(id("shock"));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        initShockEntity();
        Registry.register(BuiltInRegistries.ITEM, id("wofen_sabre"), WOFEN_SABRE);
        Registry.register(BuiltInRegistries.ITEM, id("wofen_hammer"), WOFEN_HAMMER);
        Registry.register(BuiltInRegistries.ITEM, id("wofen_bullet"), WOFEN_BULLET);
        Registry.register(BuiltInRegistries.ITEM, id("wofen_dagger"), WOFEN_DAGGER);
        Registry.register(BuiltInRegistries.ITEM, id("wofen_grenade"), WOFEN_GRENADE);
        Registry.register(BuiltInRegistries.ITEM, id("wofen_sniper"), WOFEN_SNIPER);
        registerWeaponRules();
        Registry.register(BuiltInRegistries.SOUND_EVENT, id("sniper_aim"), SNIPER_AIM_SOUND);
        Registry.register(BuiltInRegistries.SOUND_EVENT, id("hammer_charge"), HAMMER_CHARGE_SOUND);
        Registry.register(BuiltInRegistries.SOUND_EVENT, id("hammer_attack"), HAMMER_ATTACK_SOUND);
        Registry.register(BuiltInRegistries.SOUND_EVENT, id("sabre_attack"), SABRE_ATTACK_SOUND);
        Registry.register(BuiltInRegistries.SOUND_EVENT, id("sniper_shoot"), SNIPER_SHOOT_SOUND);
        Registry.register(BuiltInRegistries.SOUND_EVENT, id("shock"), SHOCK_SOUND);
        PayloadTypeRegistry.playC2S().register(SniperBulletPayload.TYPE, SniperBulletPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SniperBulletPayload.TYPE, new SniperBulletHandler());
        PayloadTypeRegistry.playC2S().register(SniperAimPayload.TYPE, SniperAimPayload.STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SniperAimPayload.TYPE, new SniperAimHandler());
        PayloadTypeRegistry.playS2C().register(HammerPryPayload.TYPE, HammerPryPayload.STREAM_CODEC);
        PayloadTypeRegistry.playS2C().register(WofenDelayPayload.TYPE, WofenDelayPayload.STREAM_CODEC);
        WofenHammerItem.init();
        org.agmas.wofen.init.ModRoles.init();
        LOGGER.info("Wofen items registered");
    }

    private static void registerWeaponRules() {
        GameUtils.registerSafeTimeItems(WOFEN_SABRE, WOFEN_HAMMER, WOFEN_BULLET, WOFEN_DAGGER, WOFEN_GRENADE, WOFEN_SNIPER);
        PlayerRuleEvents.MAINTAIN_FLIGHT.register(player -> AssaultHandler.isLeaping(player.getUUID()));
        PlayerRuleEvents.ALLOW_PRY.register((player, level, pos) ->
                player.getMainHandItem().is(WOFEN_HAMMER) && isDoor(level, pos));
        ItemCooldownModifierApi.KNIFE_COOLDOWN_TARGET.register((player, stack, current) ->
                stack.is(WOFEN_DAGGER) ? WOFEN_DAGGER : current);
        WeaponCombatEvents.BEFORE_MELEE_COMBAT.register((attack, current) -> {
            if (attack.actionKind() != WeaponCombatEvents.MeleeActionKind.KNIFE_STAB
                    || !attack.weaponStack().is(WOFEN_DAGGER) || attack.attacker().isCreative()
                    || attack.attacker().isSpectator()) return current;
            return new WeaponCombatEvents.StabVerdict.Proceed(current.resolvedTarget(), 600,
                    current.consumeWeaponStack(), current.bypassMeleeImmunity());
        });
    }

    private static boolean isDoor(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        if (level.getBlockEntity(pos) instanceof SmallDoorBlockEntity) return true;
        if (pos.getY() <= level.getMinBuildHeight()) return false;
        BlockPos below = pos.below();
        return level.hasChunkAt(below) && level.getBlockEntity(below) instanceof SmallDoorBlockEntity;
    }
}

package org.agmas.wofen.item;

import io.wifi.starrailexpress.content.item.api.SREItemProperties.LeftClickKillable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import org.agmas.wofen.Wofen;
import net.minecraft.world.item.Item;

/**
 * 太刀。持握姿势走 HeldLikeBat（继承自 WofenBatItem），左键攻击走 LeftClickKillable。
 *
 * 左键接口不能加在 WofenBatItem 上——那是太刀、动力锤、狙击枪三件共用的父类，
 * 加上去等于三件都能左键杀人。只有太刀要这个能力。
 */
public class WofenSabreItem extends WofenBatItem implements LeftClickKillable {

    public WofenSabreItem(Item.Properties properties, ResourceLocation modelPath) {
        super(properties, modelPath);
    }

    /** 先自己判一次满攻击力度再播音，避免空挥也响；然后交回接口默认击杀。 */
    @Override
    public boolean onServerAttack(ServerPlayer attacker, ServerPlayer target, ItemStack mainhandItem) {
        if (attacker.getAttackStrengthScale(0.75F) >= 1f) {
            attacker.level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(),
                    Wofen.SABRE_ATTACK_SOUND, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
        return LeftClickKillable.super.onServerAttack(attacker, target, mainhandItem);
    }
}

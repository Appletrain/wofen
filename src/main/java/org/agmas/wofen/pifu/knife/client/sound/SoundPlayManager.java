package org.agmas.wofen.pifu.knife.client.sound;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * TaCZ 的 {@code com.tacz.guns.client.sound.SoundPlayManager} 在我们这里不需要（MCS2 刀包自带音效但
 * 我们暂时不播放），保留同名占位以便移植代码原样编译。要接音效时在 {@link #playClientSound} 里实现。
 */
public final class SoundPlayManager {

    private SoundPlayManager() {
    }

    public static void playClientSound(Entity entity, ResourceLocation soundName, float volume, float pitch, int distance) {
        // no-op: MCS2 knife sounds are not wired up yet
    }
}

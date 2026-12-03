package org.agmas.wofen.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.agmas.wofen.Wofen;
import org.agmas.wofen.pifu.knife.client.McsKnifeAssets;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 手持太刀时自动关掉 firstperson 模组（等价于按一次 F6），换回别的物品再打开。
 *
 * <p>用反射接 {@code dev.tr7zw.firstperson.FirstPersonModelCore}，因为 firstperson 是软依赖，
 * 装不装都要能启动。只有"当前状态确实要变"时才写，避免每 tick 覆盖玩家手动按的 F6。</p>
 */
public final class WofenFirstPersonLock {

    private static Object core;
    private static Method isEnabled;
    private static Method setEnabled;
    private static boolean available;
    private static boolean probed;
    /** 当前关闭状态是不是我们造成的；不是就不负责打开。 */
    private static boolean ownedOff;

    private WofenFirstPersonLock() {
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (!probed) {
            probe();
        }
        if (!available) {
            return;
        }
        boolean wantOff = McsKnifeAssets.skinIdOf(mc.player.getMainHandItem()) != null;
        try {
            boolean now = (Boolean) isEnabled.invoke(core);
            if (wantOff && now) {
                setEnabled.invoke(core, false);
                ownedOff = true;
            } else if (!wantOff && ownedOff && !now) {
                setEnabled.invoke(core, true);
                ownedOff = false;
            }
        } catch (Throwable throwable) {
            available = false;
            org.agmas.wofen.pifu.knife.KnifeLog.LOGGER.warn("firstperson toggle unavailable", throwable);
        }
    }

    private static void probe() {
        probed = true;
        try {
            Class<?> type = Class.forName("dev.tr7zw.firstperson.FirstPersonModelCore");
            Field instanceField = type.getField("instance");
            core = instanceField.get(null);
            if (core == null) {
                return;
            }
            isEnabled = type.getMethod("isEnabled");
            setEnabled = type.getMethod("setEnabled", boolean.class);
            available = true;
            org.agmas.wofen.pifu.knife.KnifeLog.LOGGER.info("firstperson toggle hooked");
        } catch (Throwable ignored) {
            available = false;
        }
    }
}

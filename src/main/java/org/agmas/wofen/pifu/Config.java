package org.agmas.wofen.pifu;

import java.util.HashMap;
import java.util.Map;

/** 渲染微调常量（原 pifu 工程 的替身，宿主无配置系统时全部取零）。 */
public final class Config {
    public static final Map<String, float[]> knifeTweakPerSkin = new HashMap<>();
    public static final float[] knifeThirdPersonOffset = {0f, 0f, 0f};
    public static final float[] knifeThirdPersonRotation = {0f, 0f, 0f};
    public static final float knifeThirdPersonScale = 1f;
    public static final float[] knifeFirstPersonOffset = {0f, 0f, 0f};
    public static final float[] knifeFirstPersonRotation = {0f, 0f, 0f};
    public static final float knifeFirstPersonScale = 1f;

    private Config() {
    }
}

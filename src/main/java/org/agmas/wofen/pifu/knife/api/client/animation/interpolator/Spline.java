/*
 * Decompiled with CFR 0.152.
 */
package org.agmas.wofen.pifu.knife.api.client.animation.interpolator;

import org.agmas.wofen.pifu.knife.api.client.animation.AnimationChannelContent;
import org.agmas.wofen.pifu.knife.api.client.animation.interpolator.Interpolator;

public class Spline
implements Interpolator {
    @Override
    public void compile(AnimationChannelContent content) {
    }

    @Override
    public float[] interpolate(int indexFrom, int indexTo, float alpha) {
        return new float[]{0.0f, 0.0f, 0.0f, 1.0f};
    }

    @Override
    public Interpolator clone() {
        return null;
    }
}


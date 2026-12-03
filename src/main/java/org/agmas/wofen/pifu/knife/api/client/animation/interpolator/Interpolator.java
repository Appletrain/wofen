/*
 * Decompiled with CFR 0.152.
 */
package org.agmas.wofen.pifu.knife.api.client.animation.interpolator;

import org.agmas.wofen.pifu.knife.api.client.animation.AnimationChannelContent;

public interface Interpolator
extends Cloneable {
    public void compile(AnimationChannelContent var1);

    public float[] interpolate(int var1, int var2, float var3);

    public Interpolator clone();
}


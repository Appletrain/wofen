/*
 * Decompiled with CFR 0.152.
 */
package org.agmas.wofen.pifu.knife.api.client.animation.interpolator;

import org.agmas.wofen.pifu.knife.api.client.animation.interpolator.Interpolator;
import org.agmas.wofen.pifu.knife.api.client.animation.interpolator.Linear;
import org.agmas.wofen.pifu.knife.api.client.animation.interpolator.SLerp;
import org.agmas.wofen.pifu.knife.api.client.animation.interpolator.Spline;
import org.agmas.wofen.pifu.knife.api.client.animation.interpolator.Step;

public class InterpolatorUtil {
    public static Interpolator fromInterpolation(InterpolatorType interpolation) {
        switch (interpolation) {
            case SPLINE: {
                return new Spline();
            }
            case STEP: {
                return new Step();
            }
            case SLERP: {
                return new SLerp();
            }
        }
        return new Linear();
    }

    public static enum InterpolatorType {
        LINEAR,
        SLERP,
        SPLINE,
        STEP;

    }
}


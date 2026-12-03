/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  javax.annotation.Nullable
 */
package org.agmas.wofen.pifu.knife.api.client.animation;

import org.agmas.wofen.pifu.knife.api.client.animation.AnimationListener;
import org.agmas.wofen.pifu.knife.api.client.animation.ObjectAnimationChannel;

public interface AnimationListenerSupplier {
    public AnimationListener supplyListeners(String var1, ObjectAnimationChannel.ChannelType var2);
}


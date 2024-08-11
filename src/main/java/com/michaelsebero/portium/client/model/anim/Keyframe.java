package com.michaelsebero.portium.client.model.anim;

/** 1.19's Keyframe: a target vector at a time (seconds), reached by an interpolation from the frame before. */
public final class Keyframe {

    public final float timestamp;
    public final Vec3f target;
    public final AnimationChannel.Interpolation interpolation;

    public Keyframe(float timestamp, Vec3f target, AnimationChannel.Interpolation interpolation) {
        this.timestamp = timestamp;
        this.target = target;
        this.interpolation = interpolation;
    }
}

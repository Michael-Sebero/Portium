package com.michaelsebero.portium.client.model.anim;

/** A mutable three-float vector (1.19's animation code uses JOML's Vector3f). */
public final class Vec3f {

    public float x;
    public float y;
    public float z;

    public Vec3f(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vec3f set(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }
}

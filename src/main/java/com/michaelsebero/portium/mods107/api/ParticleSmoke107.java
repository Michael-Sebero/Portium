package com.michaelsebero.portium.mods107.api;

import net.minecraft.client.particle.ParticleSmokeNormal;
import net.minecraft.world.World;

/** 1.7.10's {@code EntitySmokeFX}, made by mods directly (1.12's smoke particle keeps its constructors protected). */
public class ParticleSmoke107 extends ParticleSmokeNormal {

    public ParticleSmoke107(World world, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        this(world, x, y, z, xSpeed, ySpeed, zSpeed, 1.0F);
    }

    public ParticleSmoke107(World world, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, float scale) {
        super(world, x, y, z, xSpeed, ySpeed, zSpeed, scale);
    }

    /** 1.7.10's {@code noClip} (the particle was an entity): 1.12's particles collide unless told not to. */
    public boolean portium$noClip() {
        return !this.canCollide;
    }

    public void portium$setNoClip(boolean noClip) {
        this.canCollide = !noClip;
    }
}

package com.michaelsebero.portium.mods107.api;

import net.minecraft.client.particle.Particle;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * A particle where 1.7.10 code expects an entity (1.7.10's particles were entities: Ars Magica 2 hands its lightning
 * and particles to code taking an Entity, for their position). It stands at the particle's place (refreshed each time
 * it's asked for, ClientShims107.particleEntity), and killing it ends the particle.
 */
public class ParticleEntity107 extends Entity {

    private final Particle particle;

    public ParticleEntity107(World world, Particle particle) {
        super(world);
        this.particle = particle;
    }

    public Particle particle() {
        return this.particle;
    }

    @Override
    public void setDead() {
        super.setDead();
        this.particle.setExpired();
    }

    @Override
    public boolean isEntityAlive() {
        return this.particle.isAlive();
    }

    @Override
    protected void entityInit() {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {}
}

package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.mc.entity.EntityType;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.world.World;

/**
 * What a 1.16 mod's lightning bolts extend (Ars Nouveau's spell lightning): 1.12's bolt, made as 1.16's is, from its entity type
 * and the world, then placed by the mod. It does no fire of its own (1.12's constructor lights fires where it's made, at a place
 * the mod hasn't given yet).
 */
public class LightningBoltEntity116 extends EntityLightningBolt {

    public LightningBoltEntity116(EntityType<?> type, World world) {
        super(world, 0.0D, 0.0D, 0.0D, true);
    }

    private float damage116 = 5.0F;

    /** Forge 1.16's: the damage the bolt does to what it strikes (the mod applies it). */
    public float getDamage() {
        return this.damage116;
    }

    public void setDamage(float damage) {
        this.damage116 = damage;
    }
}

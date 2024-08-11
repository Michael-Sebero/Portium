package com.michaelsebero.portium.mods107.api;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAttackMelee;

import javax.annotation.Nullable;

/**
 * 1.7.10's {@code EntityAIAttackOnCollide}: 1.12's melee attack, which can also be limited to targets of one class
 * (1.7.10's constructor taking a class; 1.12 attacks whatever the mob targets). Mods also extend it (Witchery).
 */
public class EntityAIAttackOnCollide107 extends EntityAIAttackMelee {

    @Nullable private final Class<?> targetClass;

    public EntityAIAttackOnCollide107(EntityCreature attacker, Class<?> targetClass, double speed, boolean longMemory) {
        super(attacker, speed, longMemory);
        this.targetClass = targetClass;
    }

    public EntityAIAttackOnCollide107(EntityCreature attacker, double speed, boolean longMemory) {
        this(attacker, null, speed, longMemory);
    }

    @Override
    public boolean shouldExecute() {
        if (!super.shouldExecute()) return false;
        EntityLivingBase target = this.attacker.getAttackTarget();
        return this.targetClass == null || this.targetClass.isInstance(target);
    }
}

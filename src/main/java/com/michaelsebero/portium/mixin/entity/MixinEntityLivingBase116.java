package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.EntityLivingBase;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.16's {@code LivingEntity} methods 1.12's has no form of, which 1.16 mods' mobs call on themselves (Cataclysm's bosses
 * and revenants).
 */
@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBase116 {

    @org.spongepowered.asm.mixin.Shadow protected int recentlyHit;

    @org.spongepowered.asm.mixin.Shadow protected abstract boolean canDropLoot();

    @org.spongepowered.asm.mixin.Shadow protected abstract void dropLoot(boolean wasRecentlyHit, int lootingModifier, net.minecraft.util.DamageSource source);

    /**
     * 1.16's {@code spawnDrops(source)}: what 1.12's onDeath drops, by the loot table with the killer's looting, through
     * Forge's drops event (Cataclysm's bosses call it at the end of their own death).
     */
    public void func_213345_d(net.minecraft.util.DamageSource source) {
        EntityLivingBase self = (EntityLivingBase) (Object) this;
        if (self.world.isRemote) return;
        int looting = net.minecraftforge.common.ForgeHooks.getLootingLevel(self, source.getTrueSource(), source);
        self.captureDrops = true;
        self.capturedDrops.clear();
        if (this.canDropLoot() && self.world.getGameRules().getBoolean("doMobLoot")) this.dropLoot(this.recentlyHit > 0, looting, source);
        self.captureDrops = false;
        if (!net.minecraftforge.common.ForgeHooks.onLivingDrops(self, source, self.capturedDrops, looting, this.recentlyHit > 0)) {
            for (net.minecraft.entity.item.EntityItem item : self.capturedDrops) self.world.spawnEntity(item);
        }
    }

    /** 1.16's {@code canAttack(target)}: any living thing, unless a mob says otherwise. */
    public boolean func_213336_c(EntityLivingBase target) {
        return true;
    }

    /**
     * 1.16's {@code createWitherRose(killer)}, which a mob overriding 1.16's {@code die} calls: Portium's wither roses are
     * left on the death event ({@code WitherRoses}), which such a mob still posts, so nothing more here.
     */
    public void func_226298_f_(EntityLivingBase killer) {}

    /**
     * 1.16's {@code createSpawnPacket()}, which a 1.16 mob calls on its super: Forge 1.12 sends spawns of mods' mobs by
     * its own packet, so there is none of 1.16's to make.
     */
    public net.minecraft.network.Packet<?> func_213297_N() {
        return null;
    }

    /** 1.16's {@code applyKnockback(strength, x, z)}: 1.12's knock-back, by no one. */
    public void func_233627_a_(float strength, double x, double z) {
        ((EntityLivingBase) (Object) this).knockBack(null, strength, x, z);
    }
}

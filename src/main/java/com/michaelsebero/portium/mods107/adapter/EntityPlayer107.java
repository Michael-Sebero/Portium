package com.michaelsebero.portium.mods107.adapter;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** Template (see TraitCopy107) for a 1.7.10 mod's players (fake players): what 1.12's player asks of a subclass. */
public abstract class EntityPlayer107 extends EntityPlayer {

    public EntityPlayer107(World world, GameProfile profile) {
        super(world, profile);
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCreative() {
        return false;
    }
}

package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.storage.WorldSavedData;

/** What a 1.7.10 mod's saved data extends: 1.7.10's {@code writeToNBT} returned nothing. */
public abstract class WorldSavedData107 extends WorldSavedData {

    public WorldSavedData107(String name) {
        super(name);
    }

    /** {@code writeToNBT(tag)}, 1.7.10's. */
    public abstract void func_76187_b(NBTTagCompound tag);

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        func_76187_b(tag);
        return tag;
    }
}

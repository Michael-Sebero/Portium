package com.michaelsebero.portium.tile;

import net.minecraft.nbt.NBTTagCompound;

/**
 * A hanging sign (1.20): a sign whose ceiling kind also keeps whether it is "attached" (its chains meet in a V, as
 * when hung under something narrow or placed sneaking), which 1.20 keeps in the block state.
 */
public class TileEntityHangingSign extends TileEntityPortiumSign {

    private boolean attached;

    public boolean isAttached() {
        return this.attached;
    }

    public void setAttached(boolean attached) {
        this.attached = attached;
        this.markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.attached = tag.getBoolean("portium:attached");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("portium:attached", this.attached);
        return tag;
    }
}

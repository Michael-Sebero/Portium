package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;

import javax.annotation.Nullable;

/**
 * What a 1.7.10 mod's tile entities extend: 1.12's tile entity that ticks by 1.7.10's {@code updateEntity} (where Forge's {@code canUpdate} says so), writes
 * its data by 1.7.10's {@code writeToNBT} (a method of no return value, 1.12's returns the tag) and sends 1.7.10's description packet.
 */
public class TileEntity107 extends TileEntity implements ITickable {

    /** Forge 1.7.10's {@code canUpdate()}. */
    public boolean canUpdate() {
        return true;
    }

    /** {@code updateEntity()}. */
    public void func_145845_h() {}

    @Override
    public void update() {
        if (canUpdate()) func_145845_h();
    }

    /** {@code writeToNBT(tag)}, 1.7.10's: the tile's own data, to which a mod adds its own. */
    public void func_145841_b(NBTTagCompound tag) {
        super.writeToNBT(tag);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        func_145841_b(tag);
        return tag;
    }

    /** {@code getDescriptionPacket()}. */
    @Nullable
    public Packet<?> func_145844_m() {
        return null;
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        Packet<?> packet = func_145844_m();
        return packet instanceof SPacketUpdateTileEntity ? (SPacketUpdateTileEntity) packet : null;
    }

    /**
     * The tile's data in a chunk's packet: 1.7.10 sent each tile its description packet; 1.12 puts an update tag in the
     * chunk (only the id and position by default, so a generated tile, a banner, arrived without its colour or facing).
     * The description packet's tag, with the position 1.12 reads.
     */
    @Override
    public NBTTagCompound getUpdateTag() {
        SPacketUpdateTileEntity packet = getUpdatePacket();
        if (packet == null) return super.getUpdateTag();
        NBTTagCompound tag = com.michaelsebero.portium.util.SideSafe.packetNbt(packet).copy();
        NBTTagCompound base = super.getUpdateTag();
        for (String key : base.getKeySet()) if (!tag.hasKey(key)) tag.setTag(key, base.getTag(key));
        tag.setBoolean("portium$description", true);
        return tag;
    }

    /** A chunk's tag of this tile: a description packet's goes to the mod's {@code onDataPacket}, as 1.7.10's did. */
    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        if (tag.getBoolean("portium$description")) {
            tag.removeTag("portium$description");
            onDataPacket(null, new SPacketUpdateTileEntity(this.pos, 0, tag));
            return;
        }
        super.handleUpdateTag(tag);
    }

    /** {@code getBlockMetadata()}. */
    public int func_145832_p() {
        return this.world == null ? 0 : this.world.getBlockState(this.pos).getBlock().getMetaFromState(this.world.getBlockState(this.pos));
    }

    /** {@code getBlockType()}. */
    public net.minecraft.block.Block func_145838_q() {
        return this.world == null ? net.minecraft.init.Blocks.AIR : this.world.getBlockState(this.pos).getBlock();
    }
}

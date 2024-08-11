package com.michaelsebero.portium.block.sculk;

import com.michaelsebero.portium.init.PortiumSounds;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The catalyst's spreader (SculkCatalystBlockEntity): updated every tick, saved with the block. */
public class TileEntitySculkCatalyst extends TileEntity implements ITickable {

    public static final int RANGE = 8;
    private final SculkSpreader spreader = SculkSpreader.createLevelSpreader();
    private static final java.util.Map<World, java.util.Set<TileEntitySculkCatalyst>> LOADED = new java.util.WeakHashMap<>();

    public SculkSpreader spreader() {
        return this.spreader;
    }

    @Override
    public void update() {
        if (!this.world.isRemote) this.spreader.updateCursors(this.world, this.pos, this.world.rand, true);
    }

    /** A mob with {@code experience} to drop died near the catalyst: its charge starts half a block above where it died. */
    public void consume(EntityLivingBase entity, int experience) {
        this.spreader.addCursors(new BlockPos(entity.posX, entity.posY + 0.5, entity.posZ), experience);
        IBlockState state = this.world.getBlockState(this.pos);
        if (state.getBlock() instanceof BlockSculkCatalyst) {
            this.world.setBlockState(this.pos, state.withProperty(BlockSculkCatalyst.BLOOM, true), 3);
            this.world.scheduleUpdate(this.pos, state.getBlock(), 8);
        }
        this.world.playSound(null, this.pos, PortiumSounds.BLOCK_SCULK_CATALYST_BLOOM, SoundCategory.BLOCKS, 2.0F, 0.6F + this.world.rand.nextFloat() * 0.4F);
        this.markDirty();
    }

    /** The loaded catalyst nearest to a place, within 8 blocks of it, or null. */
    @javax.annotation.Nullable
    public static TileEntitySculkCatalyst nearest(World world, double x, double y, double z) {
        java.util.Set<TileEntitySculkCatalyst> loaded = LOADED.get(world);
        if (loaded == null) return null;
        TileEntitySculkCatalyst best = null;
        double bestDistance = RANGE * RANGE;
        for (TileEntitySculkCatalyst catalyst : loaded.toArray(new TileEntitySculkCatalyst[0])) {
            if (catalyst.isInvalid()) {
                loaded.remove(catalyst);
                continue;
            }
            double distance = catalyst.pos.distanceSqToCenter(x, y, z);
            if (distance <= bestDistance) {
                best = catalyst;
                bestDistance = distance;
            }
        }
        return best;
    }

    @Override
    public void onLoad() {
        if (!this.world.isRemote) LOADED.computeIfAbsent(this.world, w -> new java.util.LinkedHashSet<>()).add(this);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        java.util.Set<TileEntitySculkCatalyst> loaded = this.world == null ? null : LOADED.get(this.world);
        if (loaded != null) loaded.remove(this);
    }

    @Override
    public void onChunkUnload() {
        java.util.Set<TileEntitySculkCatalyst> loaded = LOADED.get(this.world);
        if (loaded != null) loaded.remove(this);
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.spreader.load(tag);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        this.spreader.save(tag);
        return super.writeToNBT(tag);
    }
}

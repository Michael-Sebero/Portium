package com.michaelsebero.portium.modern.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.mc.tileentity.TileEntityType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What a 1.13 mod's tile entities extend instead of 1.12's {@code TileEntity}: one made with its 1.13 type, which
 * survives changes to its block's state as 1.13's tile entities do (Forge 1.12 replaces a modded tile entity on any
 * state change).
 */
public class ModernTileEntity extends TileEntity {

    private final TileEntityType<?> type;

    public ModernTileEntity(TileEntityType<?> type) {
        this.type = type;
    }

    @Srg("func_200662_C")
    public TileEntityType<?> getType() {
        return this.type;
    }

    /** The block's state as last seen, as 1.13+'s TileEntity keeps it (cachedBlockState). */
    @javax.annotation.Nullable
    private IBlockState portium$cachedState;

    /**
     * 1.13+'s {@code getBlockState()}: read from the world once and kept until the block changes. While the block is
     * being removed it still answers the block's own state (the world has air there by then), as Create's fans and
     * valves read it in their removal; read afresh each time, that was air and their own properties weren't in it.
     */
    @Srg("func_195044_w")
    public IBlockState getBlockState() {
        if (this.world == null) return Blocks.AIR.getDefaultState();
        if (this.portium$cachedState == null) this.portium$cachedState = this.world.getBlockState(this.pos);
        return this.portium$cachedState;
    }

    /**
     * Run while the block that had this tile entity is replaced, with the tile entity answering that block's old
     * state. 1.16's chunk sets the new state, calls {@code onReplaced}, and only then clears the tile entity's cached
     * state, so a tile entity still answers its own block during removal. Here the cache fills lazily, and one placed
     * and removed in the same tick (before its first tick read it) would read the new state (air) from the world.
     * The cache is cleared again afterwards, so a tile entity that outlives the change reads the new state.
     */
    public void portium$whileReplaced(IBlockState oldState, Runnable replaced) {
        IBlockState cached = this.portium$cachedState;
        if (cached == null) this.portium$cachedState = oldState;
        try {
            replaced.run();
        } finally {
            if (cached == null) this.portium$cachedState = null;
        }
    }

    /** 1.12 calls this where 1.13+ clears its cached state (the chunk setting a new state for the block that has it). */
    @Override
    public void updateContainingBlockInfo() {
        super.updateContainingBlockInfo();
        this.portium$cachedState = null;
    }

    @Override
    public void setPos(BlockPos pos) {
        super.setPos(pos);
        this.portium$cachedState = null;
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }
}

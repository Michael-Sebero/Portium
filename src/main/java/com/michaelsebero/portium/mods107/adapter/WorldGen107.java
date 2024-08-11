package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

import java.util.Random;

/** What a 1.7.10 mod's world generators extend (and the template of copies for trees): 1.12's {@code generate(world, random, pos)} calls 1.7.10's. */
public abstract class WorldGen107 extends WorldGenerator implements LegacyWorldGen107 {

    public WorldGen107() {
        super();
    }

    public WorldGen107(boolean notify) {
        super(notify);
    }

    @Override
    public boolean func_76484_a(World world, Random random, int x, int y, int z) {
        return false;
    }

    /** {@code setBlockAndNotifyAdequately(world, x, y, z, block, meta)}. */
    protected void func_150516_a(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        setBlockAndNotifyAdequately(world, new BlockPos(x, y, z), com.michaelsebero.portium.mods107.shim.LegacyBlocks107.stateOf(block, meta));
    }

    @Override
    public boolean generate(World world, Random random, BlockPos pos) {
        // A nested run of the same generator (populating a chunk its tree reached into) mustn't leave its fields changed.
        Object state = GenState107.enter(this);
        try {
            return func_76484_a(world, random, pos.getX(), pos.getY(), pos.getZ());
        } finally {
            GenState107.exit(this, state);
        }
    }
}

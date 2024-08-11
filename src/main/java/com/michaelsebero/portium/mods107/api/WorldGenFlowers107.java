package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

import java.util.Random;

/**
 * 1.7.10's {@code WorldGenFlowers}: a patch of one flower block (with a metadata), which 1.12 made a generator of its
 * own flower types. Mods extend it with their own flowers (Ars Magica 2's), with Portium's 1.7.10 generator adapter
 * copied on top as for any generator.
 */
public class WorldGenFlowers107 extends WorldGenerator {

    /** 1.7.10's {@code field_150552_a} and {@code field_150551_b}: the flower and its metadata. */
    protected Block field_150552_a;
    protected int field_150551_b;

    public WorldGenFlowers107(Block flower) {
        this.field_150552_a = flower;
    }

    /** 1.7.10's {@code func_150550_a(block, meta)}: another flower. */
    public void func_150550_a(Block flower, int meta) {
        this.field_150552_a = flower;
        this.field_150551_b = meta;
    }

    /** 1.7.10's patch: 64 tries around the spot, on air where the flower can stand. */
    @Override
    public boolean generate(World world, Random random, BlockPos pos) {
        for (int i = 0; i < 64; i++) {
            BlockPos at = pos.add(random.nextInt(8) - random.nextInt(8), random.nextInt(4) - random.nextInt(4), random.nextInt(8) - random.nextInt(8));
            if (world.isAirBlock(at) && this.field_150552_a.canPlaceBlockAt(world, at)) {
                world.setBlockState(at, this.field_150552_a.getStateFromMeta(this.field_150551_b), 2);
            }
        }
        return true;
    }
}

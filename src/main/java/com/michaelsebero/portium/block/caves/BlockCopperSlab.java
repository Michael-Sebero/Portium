package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.block.building.BlockPortiumSlab;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** Cut copper slabs at one stage of weathering, waxed or not (1.17): the half block and the double block. */
public final class BlockCopperSlab {

    private static void setUp(BlockPortiumSlab slab, boolean waxed) {
        slab.withSound(PortiumSoundTypes.COPPER);
        slab.setHardness(3.0F).setResistance(6.0F * 5.0F / 3.0F);
        slab.setHarvestLevel("pickaxe", 1);
        slab.setTickRandomly(!waxed);
    }

    public static class Half extends BlockPortiumSlab.Half implements Copper.Weathering {
        private final Copper.Age age;
        private final boolean waxed;

        public Half(Copper.Age age, boolean waxed) {
            super(Material.IRON, BlockCopper.mapColor(age));
            this.age = age;
            this.waxed = waxed;
            setUp(this, waxed);
        }

        @Override
        public Copper.Age getAge() {
            return this.age;
        }

        @Override
        public boolean isWaxed() {
            return this.waxed;
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {}

        @Override
        public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
            Copper.randomTick(world, pos, state, random);
        }
    }

    public static class Double extends BlockPortiumSlab.Double implements Copper.Weathering {
        private final Copper.Age age;
        private final boolean waxed;

        public Double(Copper.Age age, boolean waxed, Block half) {
            super(Material.IRON, BlockCopper.mapColor(age), half);
            this.age = age;
            this.waxed = waxed;
            setUp(this, waxed);
        }

        @Override
        public Copper.Age getAge() {
            return this.age;
        }

        @Override
        public boolean isWaxed() {
            return this.waxed;
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {}

        @Override
        public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
            Copper.randomTick(world, pos, state, random);
        }
    }

    private BlockCopperSlab() {}
}

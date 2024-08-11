package com.michaelsebero.portium.block.caves;

import net.minecraft.block.Block;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.init.Items;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;
import java.util.function.Supplier;

/**
 * Budding amethyst (1.17): on one random tick in five, grows a bud on a random face (into air or still water) or
 * grows the bud already there a stage. Drops nothing, not even with silk touch, and breaks when pushed.
 */
public class BlockBuddingAmethyst extends BlockAmethyst {

    /** Small bud, medium bud, large bud, cluster. */
    private final Supplier<Block[]> stages;

    public BlockBuddingAmethyst(Supplier<Block[]> stages) {
        this.stages = stages;
        this.setTickRandomly(true);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {}

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (random.nextInt(5) != 0) return;
        EnumFacing direction = EnumFacing.values()[random.nextInt(6)];
        BlockPos at = pos.offset(direction);
        IBlockState there = world.getBlockState(at);
        Block[] stages = this.stages.get();
        Block grown = null;
        if (there.getBlock().isAir(there, world, at) || (there.getBlock() == net.minecraft.init.Blocks.WATER
                && there.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0)) {
            grown = stages[0];
        } else {
            for (int i = 0; i < stages.length - 1; i++) {
                if (there.getBlock() == stages[i] && there.getValue(BlockAmethystCluster.FACING) == direction) {
                    grown = stages[i + 1];
                    break;
                }
            }
        }
        if (grown != null) world.setBlockState(at, grown.getDefaultState().withProperty(BlockAmethystCluster.FACING, direction), 3);
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        return false;
    }
}

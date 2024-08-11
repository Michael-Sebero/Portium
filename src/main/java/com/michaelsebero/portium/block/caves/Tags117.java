package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockStone;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

/** 1.18.2's block tags the cave blocks and features use, over 1.12's blocks and Portium's. */
public final class Tags117 {

    /** #dirt: dirt (all kinds), grass, podzol, mycelium, rooted dirt, moss block. */
    public static boolean dirt(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.DIRT || block == Blocks.GRASS || block == Blocks.MYCELIUM || (block != Blocks.AIR
                && (block == PortiumBlocks.ROOTED_DIRT || block == PortiumBlocks.MOSS_BLOCK || block == PortiumBlocks.MUD || block == PortiumBlocks.MUDDY_MANGROVE_ROOTS));
    }

    /** #base_stone_overworld: stone, granite, diorite, andesite, tuff, deepslate. */
    public static boolean baseStone(IBlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.STONE) {
            BlockStone.EnumType type = state.getValue(BlockStone.VARIANT);
            return type == BlockStone.EnumType.STONE || type == BlockStone.EnumType.GRANITE || type == BlockStone.EnumType.DIORITE
                    || type == BlockStone.EnumType.ANDESITE;
        }
        return block != Blocks.AIR && (block == PortiumBlocks.TUFF || block == PortiumBlocks.DEEPSLATE);
    }

    public static boolean caveVines(IBlockState state) {
        return state.getBlock() instanceof BlockCaveVines;
    }

    public static boolean mossReplaceable(IBlockState state) {
        return baseStone(state) || caveVines(state) || dirt(state);
    }

    public static boolean lushGroundReplaceable(IBlockState state) {
        Block block = state.getBlock();
        return mossReplaceable(state) || block == Blocks.CLAY || block == Blocks.GRAVEL || block == Blocks.SAND;
    }

    public static boolean terracotta(IBlockState state) {
        return state.getBlock() == Blocks.HARDENED_CLAY || state.getBlock() == Blocks.STAINED_HARDENED_CLAY;
    }

    public static boolean azaleaRootReplaceable(IBlockState state) {
        Block block = state.getBlock();
        return baseStone(state) || dirt(state) || terracotta(state) || block == Blocks.SAND || block == Blocks.CLAY || block == Blocks.GRAVEL
                || block == Blocks.SNOW || (block != Blocks.AIR && block == PortiumBlocks.POWDER_SNOW);
    }

    public static boolean azaleaGrowsOn(IBlockState state) {
        Block block = state.getBlock();
        return dirt(state) || block == Blocks.SAND || terracotta(state) || block == Blocks.SNOW || (block != Blocks.AIR && block == PortiumBlocks.POWDER_SNOW);
    }

    public static boolean smallDripleafPlaceable(IBlockState state) {
        return state.getBlock() == Blocks.CLAY || (state.getBlock() != Blocks.AIR && state.getBlock() == PortiumBlocks.MOSS_BLOCK);
    }

    public static boolean bigDripleafPlaceable(IBlockState state) {
        return smallDripleafPlaceable(state) || dirt(state) || state.getBlock() == Blocks.FARMLAND;
    }

    /** Replaceable by plants as 1.18's air / replaceable plant materials are (air, grass, snow layers, water). */
    public static boolean replaceable(IBlockState state) {
        Material material = state.getMaterial();
        return material == Material.AIR || material == Material.VINE || material == Material.SNOW && state.getBlock() == Blocks.SNOW_LAYER;
    }

    private Tags117() {}
}

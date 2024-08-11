package com.michaelsebero.portium.world.v118.surface;

import com.michaelsebero.portium.world.v118.terrain.Blocks118;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockSand;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;

/** The blocks 1.18's surface rules and SurfaceSystem place, as 1.12 (or Portium) has them. */
final class SurfaceBlocks118 {

    final IBlockState AIR = Blocks.AIR.getDefaultState();
    final IBlockState BEDROCK = Blocks.BEDROCK.getDefaultState();
    final IBlockState TERRACOTTA = Blocks.HARDENED_CLAY.getDefaultState();
    final IBlockState WHITE_TERRACOTTA = terracotta(EnumDyeColor.WHITE);
    final IBlockState ORANGE_TERRACOTTA = terracotta(EnumDyeColor.ORANGE);
    final IBlockState YELLOW_TERRACOTTA = terracotta(EnumDyeColor.YELLOW);
    final IBlockState BROWN_TERRACOTTA = terracotta(EnumDyeColor.BROWN);
    final IBlockState RED_TERRACOTTA = terracotta(EnumDyeColor.RED);
    final IBlockState LIGHT_GRAY_TERRACOTTA = terracotta(EnumDyeColor.SILVER);
    final IBlockState RED_SAND = Blocks.SAND.getDefaultState().withProperty(BlockSand.VARIANT, BlockSand.EnumType.RED_SAND);
    final IBlockState RED_SANDSTONE = Blocks.RED_SANDSTONE.getDefaultState();
    final IBlockState STONE = Blocks118.STONE;
    final IBlockState DEEPSLATE = Blocks118.DEEPSLATE;
    final IBlockState DIRT = Blocks.DIRT.getDefaultState();
    final IBlockState PODZOL = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.PODZOL);
    final IBlockState COARSE_DIRT = Blocks.DIRT.getDefaultState().withProperty(BlockDirt.VARIANT, BlockDirt.DirtType.COARSE_DIRT);
    final IBlockState MYCELIUM = Blocks.MYCELIUM.getDefaultState();
    final IBlockState GRASS_BLOCK = Blocks.GRASS.getDefaultState();
    final IBlockState CALCITE = Blocks118.CALCITE;
    final IBlockState GRAVEL = Blocks.GRAVEL.getDefaultState();
    final IBlockState SAND = Blocks.SAND.getDefaultState();
    final IBlockState SANDSTONE = Blocks.SANDSTONE.getDefaultState();
    final IBlockState PACKED_ICE = Blocks.PACKED_ICE.getDefaultState();
    final IBlockState SNOW_BLOCK = Blocks.SNOW.getDefaultState();
    final IBlockState POWDER_SNOW = Blocks118.POWDER_SNOW;
    final IBlockState ICE = Blocks.ICE.getDefaultState();
    final IBlockState WATER = Blocks.WATER.getDefaultState();
    final IBlockState MUD = com.michaelsebero.portium.world.v118.terrain.Blocks118.get("mud", Blocks.DIRT.getDefaultState());

    private static IBlockState terracotta(EnumDyeColor color) {
        return Blocks.STAINED_HARDENED_CLAY.getDefaultState().withProperty(BlockColored.COLOR, color);
    }
}

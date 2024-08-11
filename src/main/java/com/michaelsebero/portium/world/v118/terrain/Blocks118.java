package com.michaelsebero.portium.world.v118.terrain;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

/** The blocks 1.18's generation places, looked up by id once (Portium's 1.17 blocks, or a stand-in if one is turned off). */
public final class Blocks118 {

    public static final IBlockState AIR = Blocks.AIR.getDefaultState();
    public static final IBlockState STONE = Blocks.STONE.getDefaultState();
    public static final IBlockState WATER = Blocks.WATER.getDefaultState();
    public static final IBlockState LAVA = Blocks.LAVA.getDefaultState();
    public static final IBlockState BEDROCK = Blocks.BEDROCK.getDefaultState();
    public static final IBlockState GRANITE = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.GRANITE);
    public static final IBlockState DEEPSLATE = get("deepslate", STONE);
    public static final IBlockState TUFF = get("tuff", STONE);
    public static final IBlockState CALCITE = get("calcite", Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.DIORITE));
    public static final IBlockState COPPER_ORE = get("copper_ore", STONE);
    public static final IBlockState DEEPSLATE_IRON_ORE = get("deepslate_iron_ore", Blocks.IRON_ORE.getDefaultState());
    public static final IBlockState RAW_COPPER_BLOCK = get("raw_copper_block", COPPER_ORE);
    public static final IBlockState RAW_IRON_BLOCK = get("raw_iron_block", DEEPSLATE_IRON_ORE);
    public static final IBlockState POWDER_SNOW = get("powder_snow", Blocks.SNOW.getDefaultState());

    public static IBlockState get(String id, IBlockState fallback) {
        Block block = Block.getBlockFromName("minecraft:" + id);
        return block == null || block == Blocks.AIR ? fallback : block.getDefaultState();
    }

    private Blocks118() {}
}

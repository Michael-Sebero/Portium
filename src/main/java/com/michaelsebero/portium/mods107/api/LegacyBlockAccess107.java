package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;

/**
 * 1.7.10's {@code IBlockAccess} (blocks, metadata and the rest by x, y, z), which a mod's own block reader implements
 * (Ars Magica 2's GUI previews): 1.12's position-based reader is answered from it. Added to a mod class implementing
 * the 1.7.10 interface (Translator107.interfaceDefaults).
 */
public interface LegacyBlockAccess107 extends IBlockAccess {

    Block func_147439_a(int x, int y, int z);

    int func_72805_g(int x, int y, int z);

    TileEntity func_147438_o(int x, int y, int z);

    boolean func_147437_c(int x, int y, int z);

    int func_72802_i(int x, int y, int z, int light);

    Biome func_72807_a(int x, int z);

    int func_72879_k(int x, int y, int z, int side);

    /** Not part of 1.7.10's reader (a world's): the default world type. */
    default WorldType func_72912_H() {
        return WorldType.DEFAULT;
    }

    boolean isSideSolid(int x, int y, int z, ForgeDirection side, boolean otherwise);

    @Override
    @SuppressWarnings("deprecation")
    default IBlockState getBlockState(BlockPos pos) {
        Block block = func_147439_a(pos.getX(), pos.getY(), pos.getZ());
        if (block == null) return net.minecraft.init.Blocks.AIR.getDefaultState();
        try {
            return block.getStateFromMeta(func_72805_g(pos.getX(), pos.getY(), pos.getZ()));
        } catch (RuntimeException e) {
            return block.getDefaultState();
        }
    }

    @Override
    default TileEntity getTileEntity(BlockPos pos) {
        return func_147438_o(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    default boolean isAirBlock(BlockPos pos) {
        return func_147437_c(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    default int getCombinedLight(BlockPos pos, int light) {
        return func_72802_i(pos.getX(), pos.getY(), pos.getZ(), light);
    }

    @Override
    default Biome getBiome(BlockPos pos) {
        return func_72807_a(pos.getX(), pos.getZ());
    }

    @Override
    default int getStrongPower(BlockPos pos, EnumFacing direction) {
        return func_72879_k(pos.getX(), pos.getY(), pos.getZ(), direction.getIndex());
    }

    @Override
    default WorldType getWorldType() {
        return func_72912_H();
    }

    @Override
    default boolean isSideSolid(BlockPos pos, EnumFacing side, boolean otherwise) {
        return isSideSolid(pos.getX(), pos.getY(), pos.getZ(), ForgeDirection.of(side), otherwise);
    }
}

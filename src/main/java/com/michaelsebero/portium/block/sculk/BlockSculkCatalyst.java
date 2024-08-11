package com.michaelsebero.portium.block.sculk;

import java.util.Random;

import com.michaelsebero.portium.init.PortiumSoundTypes;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * The sculk catalyst (1.19): a mob that dies within 8 blocks gives it its experience instead of dropping it, which
 * becomes a charge of a {@link SculkSpreader} spreading sculk from where the mob died; the catalyst blooms for 8 ticks.
 * Light 6. Drops itself only to silk touch, else 5 experience.
 */
public class BlockSculkCatalyst extends Block implements ITileEntityProvider {

    public static final PropertyBool BLOOM = PropertyBool.create("bloom");

    public BlockSculkCatalyst() {
        super(Material.ROCK, MapColor.BLACK);
        this.setHardness(3.0F).setResistance(3.0F * 5.0F / 3.0F);
        this.setLightLevel(6 / 15.0F);
        this.setSoundType(PortiumSoundTypes.SCULK_CATALYST);
        this.setCreativeTab(net.minecraft.creativetab.CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(BLOOM, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, BLOOM);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(BLOOM, (meta & 1) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(BLOOM) ? 1 : 0;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (state.getValue(BLOOM)) world.setBlockState(pos, state.withProperty(BLOOM, false), 3);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntitySculkCatalyst();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return 5;
    }
}

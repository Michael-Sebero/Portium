package com.michaelsebero.portium.block.wild;

import com.michaelsebero.portium.api.IWaterloggableBlock;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.world.v120.feature.Trees120;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * The mangrove propagule (1.19): a sapling that also grows on clay and under water, grows a mangrove (tall 85%) with
 * no need for light, and, hanging under mangrove leaves, ages 0-4 before it drops as an item when broken.
 * 1.12's four metadata bits can't hold stage, age and hanging, so: hanging ones keep their age (0-4), planted ones
 * their stage (5, 6) and are always age 4, as 1.19 places them.
 */
public class BlockMangrovePropagule extends BlockModernSapling implements IWaterloggableBlock {

    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 4);
    public static final PropertyBool HANGING = PropertyBool.create("hanging");
    private static final AxisAlignedBB[] SHAPE_PER_AGE = {box(13), box(10), box(7), box(3), box(0)};

    private static AxisAlignedBB box(int minY) {
        return new AxisAlignedBB(7 / 16.0, minY / 16.0, 7 / 16.0, 9 / 16.0, 1.0, 9 / 16.0);
    }

    public BlockMangrovePropagule(SoundType sound) {
        super(Trees120::mangroveFromPropagule, sound);
    }

    public static IBlockState hanging(int age) {
        return PortiumBlocks.MANGROVE_PROPAGULE.getDefaultState().withProperty(HANGING, true).withProperty(AGE, age);
    }

    @Override
    protected IBlockState createDefaultState() {
        return this.blockState.getBaseState().withProperty(STAGE, 0).withProperty(AGE, 4).withProperty(HANGING, false);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, STAGE, AGE, HANGING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        if (meta <= 4) return this.getDefaultState().withProperty(HANGING, true).withProperty(AGE, meta);
        return this.getDefaultState().withProperty(STAGE, meta == 6 ? 1 : 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HANGING) ? state.getValue(AGE) : 5 + state.getValue(STAGE);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
        return this.getDefaultState();
    }

    @Override
    public EnumOffsetType getOffsetType() {
        return EnumOffsetType.XZ;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        AxisAlignedBB shape = state.getValue(HANGING) ? SHAPE_PER_AGE[state.getValue(AGE)] : SHAPE_PER_AGE[4];
        return shape.offset(state.getOffset(world, pos));
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return super.canSustainBush(state) || state.getBlock() == Blocks.CLAY;
    }

    @Override
    public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
        if (state.getBlock() == this && state.getValue(HANGING)) return world.getBlockState(pos.up()).getBlock() == PortiumBlocks.MANGROVE_LEAVES;
        return super.canBlockStay(world, pos, state);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        this.checkAndDropBlock(world, pos, state);
        if (world.isRemote || world.getBlockState(pos).getBlock() != this) return;
        if (!state.getValue(HANGING)) {
            if (random.nextInt(7) == 0) this.advanceTree(world, pos, state, random);
        } else if (state.getValue(AGE) < 4) {
            world.setBlockState(pos, state.withProperty(AGE, state.getValue(AGE) + 1), 2);
        }
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return !state.getValue(HANGING) || state.getValue(AGE) < 4;
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return state.getValue(HANGING) ? state.getValue(AGE) < 4 : super.canUseBonemeal(world, random, pos, state);
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        if (state.getValue(HANGING) && state.getValue(AGE) < 4) world.setBlockState(pos, state.withProperty(AGE, state.getValue(AGE) + 1), 2);
        else super.grow(world, random, pos, state);
    }

    /** Hanging propagules drop only when grown (age 4). */
    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return state.getValue(AGE) == 4 ? Item.getItemFromBlock(this) : Items.AIR;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }
}

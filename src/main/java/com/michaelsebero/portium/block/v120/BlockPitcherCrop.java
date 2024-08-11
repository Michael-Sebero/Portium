package com.michaelsebero.portium.block.v120;

import java.util.Random;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * PitcherCropBlock (1.20): five stages on farmland, the last two two blocks tall. Harvested ripe (age 4) it gives a
 * pitcher plant, earlier a pitcher pod. Ravagers trample it.
 */
public class BlockPitcherCrop extends BlockBush implements IGrowable {

    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 4);
    public static final PropertyBool UPPER = PropertyBool.create("upper");
    private static final AxisAlignedBB FULL_UPPER = box(3, 0, 13, 15);
    private static final AxisAlignedBB FULL_LOWER = box(3, -1, 13, 16);
    private static final AxisAlignedBB BULB = box(5, -1, 11, 3);
    private static final AxisAlignedBB CROP = box(3, -1, 13, 5);
    private static final AxisAlignedBB[] UPPER_BY_AGE = {box(3, 0, 13, 11), FULL_UPPER};
    private static final AxisAlignedBB[] LOWER_BY_AGE = {BULB, box(3, -1, 13, 14), FULL_LOWER, FULL_LOWER, FULL_LOWER};

    private final Supplier<Item> pod;
    private final Supplier<Item> plant;

    private static AxisAlignedBB box(double from, double y0, double to, double y1) {
        return new AxisAlignedBB(from / 16.0, Math.max(0, y0) / 16.0, from / 16.0, to / 16.0, y1 / 16.0, to / 16.0);
    }

    public BlockPitcherCrop(Supplier<Item> pod, Supplier<Item> plant) {
        super(Material.PLANTS);
        this.pod = pod;
        this.plant = plant;
        this.setSoundType(SoundType.PLANT);
        this.setTickRandomly(true);
        this.setCreativeTab(null);
        this.setDefaultState(this.blockState.getBaseState().withProperty(AGE, 0).withProperty(UPPER, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE, UPPER);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(AGE, Math.min(meta & 7, 4)).withProperty(UPPER, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE) | (state.getValue(UPPER) ? 8 : 0);
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return state.getBlock() == Blocks.FARMLAND;
    }

    private static boolean sufficientLight(World world, BlockPos pos) {
        return world.getLight(pos) >= 8 || world.canSeeSky(pos);
    }

    @Override
    public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
        if (state.getBlock() != this) return super.canBlockStay(world, pos, state);
        if (state.getValue(UPPER)) {
            IBlockState below = world.getBlockState(pos.down());
            return below.getBlock() == this && !below.getValue(UPPER);
        }
        IBlockState above = world.getBlockState(pos.up());
        return world.getBlockState(pos.down()).getBlock() == Blocks.FARMLAND && sufficientLight(world, pos)
                && (state.getValue(AGE) < 3 || above.getBlock() == this && above.getValue(UPPER));
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        int age = state.getValue(AGE);
        return state.getValue(UPPER) ? UPPER_BY_AGE[Math.min(Math.abs(4 - (age + 1)), 1)] : LOWER_BY_AGE[age];
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (state.getValue(AGE) == 0) return BULB;
        return state.getValue(UPPER) ? NULL_AABB : CROP;
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (entity instanceof net.minecraft.entity.monster.EntityMob && entity.getClass().getSimpleName().contains("Ravager")
                && world.getGameRules().getBoolean("mobGriefing")) {
            world.destroyBlock(pos, true);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        this.checkAndDropBlock(world, pos, state);
        if (world.getBlockState(pos).getBlock() != this || state.getValue(UPPER) || state.getValue(AGE) >= 4) return;
        float speed = GrowthSpeed.of(this, world, pos);
        if (random.nextInt((int) (25.0F / speed) + 1) == 0) this.grow(world, pos, state, 1);
    }

    private boolean canGrow(World world, BlockPos pos, IBlockState lower, int age) {
        if (lower.getValue(AGE) >= 4 || !sufficientLight(world, pos)) return false;
        if (age < 3) return true;
        IBlockState above = world.getBlockState(pos.up());
        return above.getBlock().isAir(above, world, pos.up()) || above.getBlock() == this;
    }

    private void grow(World world, BlockPos pos, IBlockState lower, int by) {
        int age = Math.min(lower.getValue(AGE) + by, 4);
        if (!this.canGrow(world, pos, lower, age)) return;
        world.setBlockState(pos, lower.withProperty(AGE, age), 2);
        if (age >= 3) world.setBlockState(pos.up(), this.getDefaultState().withProperty(AGE, age).withProperty(UPPER, true), 3);
    }

    @Nullable
    private BlockPos lower(World world, BlockPos pos, IBlockState state) {
        if (!state.getValue(UPPER)) return pos;
        IBlockState below = world.getBlockState(pos.down());
        return below.getBlock() == this && !below.getValue(UPPER) ? pos.down() : null;
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        BlockPos lower = this.lower(world, pos, state);
        return lower != null && this.canGrow(world, lower, world.getBlockState(lower), world.getBlockState(lower).getValue(AGE) + 1);
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        BlockPos lower = this.lower(world, pos, state);
        if (lower != null) this.grow(world, lower, world.getBlockState(lower), 1);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (state.getValue(UPPER)) return;
        drops.add(new ItemStack(state.getValue(AGE) >= 4 ? this.plant.get() : this.pod.get()));
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        // The other half goes too (DoublePlantBlock), dropping nothing of its own.
        BlockPos other = state.getValue(UPPER) ? pos.down() : pos.up();
        IBlockState otherState = world.getBlockState(other);
        if (otherState.getBlock() == this && otherState.getValue(UPPER) != state.getValue(UPPER)) {
            if (state.getValue(UPPER)) {
                otherState.getBlock().dropBlockAsItem(world, other, otherState, 0);
            }
            world.setBlockState(other, Blocks.AIR.getDefaultState(), 3);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(this.pod.get());
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return net.minecraft.init.Items.AIR;
    }

    @Override
    public EnumOffsetType getOffsetType() {
        return EnumOffsetType.NONE;
    }

    /** CropBlock.getGrowthSpeed (1.12's BlockCrops.getGrowthChance, which is protected). */
    static final class GrowthSpeed extends BlockCrops {
        static float of(Block block, World world, BlockPos pos) {
            return getGrowthChance(block, world, pos);
        }
    }
}

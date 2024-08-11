package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumItems;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * Cave vines (1.17): hang from a block and grow downward from their tip, now and then bearing glow berries (light 14),
 * picked by hand and grown by bone meal; climbable. The tip ({@code head}) has an age, the rest ({@code plant}) not.
 * 1.17's age runs 0-25; metadata leaves room for 0-7 beside the berries, so a tip ages one step in three growths here
 * and a vine reaches about the same length.
 */
public class BlockCaveVines extends Block implements IGrowable {

    public static final PropertyBool BERRIES = PropertyBool.create("berries");
    public static final int MAX_AGE = 7;
    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, MAX_AGE);
    private static final AxisAlignedBB HEAD_SHAPE = new AxisAlignedBB(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 1, 15 / 16.0);
    private static final AxisAlignedBB BODY_SHAPE = new AxisAlignedBB(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 1, 15 / 16.0);

    private final boolean head;

    public BlockCaveVines(boolean head) {
        super(Material.PLANTS);
        this.head = head;
        this.setSoundType(PortiumSoundTypes.CAVE_VINES);
        this.setHardness(0.0F);
        this.setTickRandomly(head);
        IBlockState state = this.blockState.getBaseState().withProperty(BERRIES, false);
        if (head) state = state.withProperty(AGE, 0);
        this.setDefaultState(state);
    }

    public boolean isHead() {
        return this.head;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        // The constructor's head isn't set yet when this runs: both blocks have the age, the plant's always 0.
        return new BlockStateContainer(this, AGE, BERRIES);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(AGE, this.head ? meta & 7 : 0).withProperty(BERRIES, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (this.head ? state.getValue(AGE) : 0) | (state.getValue(BERRIES) ? 8 : 0);
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(BERRIES) ? 14 : 0;
    }

    public static BlockCaveVines headBlock() {
        return (BlockCaveVines) PortiumBlocks.CAVE_VINES;
    }

    public static BlockCaveVines plantBlock() {
        return (BlockCaveVines) PortiumBlocks.CAVE_VINES_PLANT;
    }

    // ---- Shape ----

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.head ? HEAD_SHAPE : BODY_SHAPE;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean isLadder(IBlockState state, IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    // ---- Support and growth ----

    public static boolean canStay(IBlockAccess world, BlockPos pos) {
        BlockPos above = pos.up();
        IBlockState state = world.getBlockState(above);
        return state.getBlock() instanceof BlockCaveVines || state.getBlockFaceShape(world, above, EnumFacing.DOWN) == BlockFaceShape.SOLID;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && canStay(world, pos);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        return this.getDefaultState().withProperty(AGE, this.head ? world.rand.nextInt(MAX_AGE) : 0);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!canStay(world, pos)) {
            world.destroyBlock(pos, true);
            return;
        }
        IBlockState below = world.getBlockState(pos.down());
        boolean vineBelow = below.getBlock() instanceof BlockCaveVines;
        // A tip with vine under it becomes plant; plant with nothing under it becomes a tip (1.17's updateShape).
        if (this.head && vineBelow) {
            world.setBlockState(pos, plantBlock().getDefaultState().withProperty(BERRIES, state.getValue(BERRIES)), 2);
        } else if (!this.head && !vineBelow) {
            world.setBlockState(pos, headBlock().getDefaultState().withProperty(BERRIES, state.getValue(BERRIES))
                    .withProperty(AGE, world.rand.nextInt(MAX_AGE)), 2);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {}

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!this.head) return;
        int age = state.getValue(AGE);
        BlockPos below = pos.down();
        if (age < MAX_AGE && random.nextDouble() < 0.1 && world.isAirBlock(below)) {
            int next = random.nextInt(3) == 0 ? age + 1 : age;
            world.setBlockState(below, state.withProperty(AGE, next).withProperty(BERRIES, random.nextFloat() < 0.11F), 3);
        }
    }

    // ---- Berries ----

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX,
                                    float hitY, float hitZ) {
        if (!state.getValue(BERRIES)) return false;
        pick(world, pos, state);
        return true;
    }

    /** CaveVines.use: drops a glow berry and takes the berries off. */
    public static void pick(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            EntityItem item = new EntityItem(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(PortiumItems.GLOW_BERRIES));
            item.setDefaultPickupDelay();
            world.spawnEntity(item);
            world.playSound(null, pos, PortiumSounds.BLOCK_CAVE_VINES_PICK_BERRIES, SoundCategory.BLOCKS, 1.0F, 0.8F + world.rand.nextFloat() * 0.4F);
            world.setBlockState(pos, state.withProperty(BERRIES, false), 2);
        }
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return !state.getValue(BERRIES);
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        world.setBlockState(pos, state.withProperty(BERRIES, true), 2);
    }

    // ---- Drops ----

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return state.getValue(BERRIES) && PortiumItems.GLOW_BERRIES != null ? PortiumItems.GLOW_BERRIES : Items.AIR;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(PortiumItems.GLOW_BERRIES);
    }
}

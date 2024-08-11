package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.block.IProjectileHitBlock;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * Big dripleaf (1.17): a leaf to stand on that tilts down under whatever stands on it (unstable, partial after 10
 * ticks, full after 10 more, dropping it), springs back 100 ticks later, and stays level while powered. Bone meal adds
 * a stem under it, growing it one block up.
 */
public class BlockBigDripleaf extends Block implements IGrowable, IProjectileHitBlock {

    public enum Tilt implements IStringSerializable {
        NONE, UNSTABLE, PARTIAL, FULL;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final net.minecraft.block.properties.PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyEnum<Tilt> TILT = PropertyEnum.create("tilt", Tilt.class);
    private static final AxisAlignedBB LEAF = new AxisAlignedBB(0, 11 / 16.0, 0, 1, 15 / 16.0, 1);
    private static final AxisAlignedBB LEAF_PARTIAL = new AxisAlignedBB(0, 11 / 16.0, 0, 1, 13 / 16.0, 1);

    public BlockBigDripleaf() {
        super(Material.PLANTS);
        this.setHardness(0.1F);
        this.setSoundType(PortiumSoundTypes.BIG_DRIPLEAF);
        this.setHarvestLevel("axe", 0);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(TILT, Tilt.NONE));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, TILT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3)).withProperty(TILT, Tilt.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | state.getValue(TILT).ordinal() << 2;
    }

    // ---- Placement and support ----

    static boolean canReplace(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.AIR || block == Blocks.WATER && state.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0
                || block != Blocks.AIR && block == PortiumBlocks.SMALL_DRIPLEAF;
    }

    static boolean canStay(IBlockAccess world, BlockPos pos) {
        IBlockState below = world.getBlockState(pos.down());
        Block block = below.getBlock();
        return block instanceof BlockBigDripleaf || block instanceof BlockBigDripleafStem || Tags117.bigDripleafPlaceable(below);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && canStay(world, pos);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        IBlockState below = world.getBlockState(pos.down());
        boolean stacked = below.getBlock() instanceof BlockBigDripleaf || below.getBlock() instanceof BlockBigDripleafStem;
        return this.getDefaultState().withProperty(FACING, stacked ? below.getValue(FACING) : placer.getHorizontalFacing().getOpposite());
    }

    /** Places a leaf facing {@code facing}. */
    public static void place(World world, BlockPos pos, EnumFacing facing) {
        world.setBlockState(pos, PortiumBlocks.BIG_DRIPLEAF.getDefaultState().withProperty(FACING, facing), 3);
    }

    /** BigDripleafBlock.placeWithRandomHeight: a column of stem 2-5 high (as far as there's room) under a leaf. */
    public static void placeWithRandomHeight(World world, Random random, BlockPos pos, EnumFacing facing) {
        int height = 2 + random.nextInt(4);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(pos);
        int room = 0;
        while (room < height && !world.isOutsideBuildHeight(at) && canReplace(world.getBlockState(at))) {
            room++;
            at.move(EnumFacing.UP);
        }
        int top = pos.getY() + room - 1;
        at.setPos(pos.getX(), pos.getY(), pos.getZ());
        while (at.getY() < top) {
            BlockBigDripleafStem.place(world, at, facing);
            at.move(EnumFacing.UP);
        }
        place(world, at, facing);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!canStay(world, pos)) {
            world.destroyBlock(pos, true);
            return;
        }
        if (world.getBlockState(pos.up()).getBlock() == this) {
            // A leaf put on a leaf: the lower becomes stem.
            world.setBlockState(pos, PortiumBlocks.BIG_DRIPLEAF_STEM.getDefaultState().withProperty(FACING, state.getValue(FACING)), 2);
            return;
        }
        if (world.isBlockPowered(pos)) resetTilt(state, world, pos);
    }

    // ---- Tilting ----

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        this.entityOn(world, pos, entity);
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        this.entityOn(world, pos, entity);
    }

    private void entityOn(World world, BlockPos pos, Entity entity) {
        if (world.isRemote) return;
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != this) return;
        if (state.getValue(TILT) == Tilt.NONE && entity.onGround && entity.posY > pos.getY() + 0.6875 && !world.isBlockPowered(pos)) {
            this.setTiltAndSchedule(state, world, pos, Tilt.UNSTABLE, null);
        }
    }

    @Override
    public void onProjectileHit(World world, IBlockState state, RayTraceResult hit, Entity projectile, @Nullable Entity shooter) {
        BlockPos pos = hit.getBlockPos();
        if (pos != null && !world.isRemote) this.setTiltAndSchedule(state, world, pos, Tilt.FULL, PortiumSounds.BLOCK_BIG_DRIPLEAF_TILT_DOWN);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.isBlockPowered(pos)) {
            resetTilt(state, world, pos);
            return;
        }
        switch (state.getValue(TILT)) {
            case UNSTABLE: this.setTiltAndSchedule(state, world, pos, Tilt.PARTIAL, PortiumSounds.BLOCK_BIG_DRIPLEAF_TILT_DOWN); break;
            case PARTIAL: this.setTiltAndSchedule(state, world, pos, Tilt.FULL, PortiumSounds.BLOCK_BIG_DRIPLEAF_TILT_DOWN); break;
            case FULL: resetTilt(state, world, pos); break;
            default:
        }
    }

    private void setTiltAndSchedule(IBlockState state, World world, BlockPos pos, Tilt tilt, @Nullable SoundEvent sound) {
        world.setBlockState(pos, state.withProperty(TILT, tilt), 2);
        if (sound != null) playTiltSound(world, pos, sound);
        int delay = tilt == Tilt.FULL ? 100 : tilt == Tilt.NONE ? -1 : 10;
        if (delay > 0) world.scheduleUpdate(pos, this, delay);
    }

    private static void resetTilt(IBlockState state, World world, BlockPos pos) {
        world.setBlockState(pos, state.withProperty(TILT, Tilt.NONE), 2);
        if (state.getValue(TILT) != Tilt.NONE) playTiltSound(world, pos, PortiumSounds.BLOCK_BIG_DRIPLEAF_TILT_UP);
    }

    private static void playTiltSound(World world, BlockPos pos, SoundEvent sound) {
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0F, 0.8F + world.rand.nextFloat() * 0.4F);
    }

    // ---- Shape ----

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return new AxisAlignedBB(0, 0, 0, 1, 15 / 16.0, 1);
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(TILT)) {
            case PARTIAL: return LEAF_PARTIAL;
            case FULL: return NULL_AABB;
            default: return LEAF;
        }
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB box, List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean actual) {
        AxisAlignedBB leaf = this.getCollisionBoundingBox(state, world, pos);
        if (leaf != NULL_AABB) addCollisionBoxToList(pos, box, boxes, leaf);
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
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    // ---- Bone meal ----

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return canReplace(world.getBlockState(pos.up())) && !world.isOutsideBuildHeight(pos.up());
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        BlockBigDripleafStem.place(world, pos, facing);
        place(world, pos.up(), facing);
    }
}

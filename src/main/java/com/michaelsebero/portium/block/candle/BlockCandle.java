package com.michaelsebero.portium.block.candle;

import com.michaelsebero.portium.block.IProjectileHitBlock;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * A candle (1.17): one to four to a block, each lit one giving light 3; lit by flint and steel, a fire charge or a
 * burning projectile ({@link Candles}), put out by hand. (1.17's waterlogged candles are left out: 1.12's metadata is
 * full with count and lit.)
 */
public class BlockCandle extends Block implements IProjectileHitBlock, Candles.Lightable {

    public static final PropertyInteger CANDLES = PropertyInteger.create("candles", 1, 4);
    public static final PropertyBool LIT = PropertyBool.create("lit");

    /** The wick of each candle, by count (1.17's PARTICLE_OFFSETS). */
    static final Vec3d[][] WICKS = {
            {new Vec3d(0.5, 0.5, 0.5)},
            {new Vec3d(0.375, 0.44, 0.5), new Vec3d(0.625, 0.5, 0.44)},
            {new Vec3d(0.5, 0.313, 0.625), new Vec3d(0.375, 0.44, 0.5), new Vec3d(0.56, 0.5, 0.44)},
            {new Vec3d(0.44, 0.313, 0.56), new Vec3d(0.625, 0.44, 0.56), new Vec3d(0.375, 0.44, 0.375), new Vec3d(0.56, 0.5, 0.375)}};
    private static final AxisAlignedBB[] SHAPES = {box(7, 0, 7, 9, 6, 9), box(5, 0, 6, 11, 6, 9), box(5, 0, 6, 10, 6, 11), box(5, 0, 5, 11, 6, 10)};

    @Nullable
    public final EnumDyeColor color;

    public BlockCandle(@Nullable EnumDyeColor color) {
        super(Material.CIRCUITS, color == null ? MapColor.SAND : MapColor.getBlockColor(color));
        this.color = color;
        this.setHardness(0.1F);
        this.setSoundType(PortiumSoundTypes.CANDLE);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(CANDLES, 1).withProperty(LIT, false));
    }

    static AxisAlignedBB box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new AxisAlignedBB(x1 / 16, y1 / 16, z1 / 16, x2 / 16, y2 / 16, z2 / 16);
    }

    /** 1.13's colour name (light_gray, not silver). */
    public static String colorName(EnumDyeColor color) {
        return color == EnumDyeColor.SILVER ? "light_gray" : color.getName();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, CANDLES, LIT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(CANDLES, (meta & 3) + 1).withProperty(LIT, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(CANDLES) - 1 | (state.getValue(LIT) ? 4 : 0);
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getBlock() == this && state.getValue(LIT) ? 3 * state.getValue(CANDLES) : 0;
    }

    // ---- Support ----

    static boolean supportsCenter(IBlockAccess world, BlockPos below) {
        BlockFaceShape shape = world.getBlockState(below).getBlockFaceShape(world, below, EnumFacing.UP);
        return shape == BlockFaceShape.SOLID || shape == BlockFaceShape.CENTER || shape == BlockFaceShape.CENTER_BIG
                || shape == BlockFaceShape.MIDDLE_POLE || shape == BlockFaceShape.MIDDLE_POLE_THICK;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && supportsCenter(world, pos.down());
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!supportsCenter(world, pos.down())) world.destroyBlock(pos, true);
    }

    // ---- Lighting ----

    @Override
    public boolean canLight(IBlockState state) {
        return !state.getValue(LIT);
    }

    @Override
    public IBlockState lit(IBlockState state, boolean lit) {
        return state.withProperty(LIT, lit);
    }

    @Override
    public Vec3d[] wicks(IBlockState state) {
        return WICKS[state.getValue(CANDLES) - 1];
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (player.capabilities.allowEdit && player.getHeldItem(hand).isEmpty() && state.getValue(LIT)) {
            Candles.extinguish(world, pos, state, this);
            return true;
        }
        return false;
    }

    @Override
    public void onProjectileHit(World world, IBlockState state, RayTraceResult hit, Entity projectile, @Nullable Entity shooter) {
        BlockPos pos = hit.getBlockPos();
        if (pos != null && !world.isRemote && projectile.isBurning() && this.canLight(state)) Candles.light(world, pos, state, this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (state.getValue(LIT)) Candles.flames(world, pos, this.wicks(state), random);
    }

    // ---- Shape and drops ----

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES[state.getValue(CANDLES) - 1];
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

    @Override
    public int quantityDropped(IBlockState state, int fortune, Random random) {
        return state.getValue(CANDLES);
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(this);
    }


    static void spawnSmoke(World world, BlockPos pos, Vec3d[] wicks) {
        for (Vec3d wick : wicks) {
            world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, pos.getX() + wick.x, pos.getY() + wick.y, pos.getZ() + wick.z, 0.0, 0.1, 0.0);
        }
    }
}

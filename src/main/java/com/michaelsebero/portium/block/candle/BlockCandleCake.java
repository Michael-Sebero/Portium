package com.michaelsebero.portium.block.candle;

import com.michaelsebero.portium.block.IProjectileHitBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCake;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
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
 * A cake with a candle on it (1.17): a whole cake that a candle was put on. Lit like a candle; eating from it drops the
 * candle and leaves a cake with one slice gone; breaking it drops only the candle.
 */
public class BlockCandleCake extends Block implements IProjectileHitBlock, Candles.Lightable {

    private static final Vec3d[] WICK = {new Vec3d(0.5, 1.0, 0.5)};
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 14 / 16.0, 15 / 16.0);

    public final BlockCandle candle;

    public BlockCandleCake(BlockCandle candle) {
        super(Material.CAKE);
        this.candle = candle;
        this.setHardness(0.5F);
        this.setSoundType(SoundType.CLOTH);
        this.setDefaultState(this.blockState.getBaseState().withProperty(BlockCandle.LIT, false));
        Candles.CAKES.put(candle, this);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, BlockCandle.LIT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(BlockCandle.LIT, (meta & 1) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(BlockCandle.LIT) ? 1 : 0;
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getBlock() == this && state.getValue(BlockCandle.LIT) ? 3 : 0;
    }

    @Override
    public boolean canLight(IBlockState state) {
        return !state.getValue(BlockCandle.LIT);
    }

    @Override
    public IBlockState lit(IBlockState state, boolean lit) {
        return state.withProperty(BlockCandle.LIT, lit);
    }

    @Override
    public Vec3d[] wicks(IBlockState state) {
        return WICK;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == Items.FLINT_AND_STEEL || held.getItem() == Items.FIRE_CHARGE) return false;
        if (hitY > 0.5F && held.isEmpty() && state.getValue(BlockCandle.LIT)) {
            Candles.extinguish(world, pos, state, this);
            return true;
        }
        if (!player.canEat(false)) return false;
        if (!world.isRemote) {
            spawnAsEntity(world, pos, new ItemStack(this.candle));
            player.addStat(StatList.CAKE_SLICES_EATEN);
            player.getFoodStats().addStats(2, 0.1F);
            world.setBlockState(pos, Blocks.CAKE.getDefaultState().withProperty(BlockCake.BITES, 1), 3);
        }
        return true;
    }

    @Override
    public void onProjectileHit(World world, IBlockState state, RayTraceResult hit, Entity projectile, @Nullable Entity shooter) {
        BlockPos pos = hit.getBlockPos();
        if (pos != null && !world.isRemote && projectile.isBurning() && this.canLight(state)) Candles.light(world, pos, state, this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (state.getValue(BlockCandle.LIT)) Candles.flames(world, pos, WICK, random);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && world.getBlockState(pos.down()).getMaterial().isSolid();
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!world.getBlockState(pos.down()).getMaterial().isSolid()) world.destroyBlock(pos, true);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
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
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(this.candle);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(Items.CAKE);
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return 14;
    }
}

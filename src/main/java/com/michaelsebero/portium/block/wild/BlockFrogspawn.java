package com.michaelsebero.portium.block.wild;

import com.michaelsebero.portium.entity.passive.EntityTadpole;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import com.michaelsebero.portium.init.PortiumSounds;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 1.19's frogspawn (FrogspawnBlock): lies on still water with nothing above the water, and after 3600 to 12000 ticks
 * hatches into two to five tadpoles. Breaks without a drop; a falling block breaks it.
 */
public class BlockFrogspawn extends Block {

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 1.5D / 16.0D, 1.0D);
    private static int minHatchDelay = 3600;
    private static int maxHatchDelay = 12000;

    public BlockFrogspawn() {
        super(Material.PLANTS, MapColor.WATER);
        this.setHardness(0.0F);
        this.setSoundType(PortiumSoundTypes.FROGSPAWN);
        this.setLightOpacity(0);
    }

    /** For tests: hatch sooner (FrogspawnBlock.setHatchDelay). */
    public static void setHatchDelay(int min, int max) {
        minHatchDelay = min;
        maxHatchDelay = max;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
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

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    protected boolean canSilkHarvest() {
        return false;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock().isReplaceable(world, pos) && mayPlaceOn(world, pos.down());
    }

    /** Still water below, and no water in the cell itself. */
    public static boolean mayPlaceOn(World world, BlockPos below) {
        IBlockState water = com.michaelsebero.portium.world.waterlog.Waterlogging.withWater(world, below);
        return isWaterSource(water)
                && !com.michaelsebero.portium.world.waterlog.Waterlogging.hasWater(world, below.up());
    }

    /** 1.13's Fluids.WATER: a water block (still or, as 1.12 turns it next to a change, flowing) at level 0. */
    public static boolean isWaterSource(IBlockState state) {
        return (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER) && state.getValue(BlockLiquid.LEVEL) == 0;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        world.scheduleUpdate(pos, this, minHatchDelay + world.rand.nextInt(Math.max(1, maxHatchDelay - minHatchDelay)));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!mayPlaceOn(world, pos.down())) world.destroyBlock(pos, false);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!mayPlaceOn(world, pos.down())) {
            world.destroyBlock(pos, false);
            return;
        }
        world.destroyBlock(pos, false);
        world.playSound(null, pos, PortiumSounds.BLOCK_FROGSPAWN_HATCH, SoundCategory.BLOCKS, 1.0F, 1.0F);
        int count = 2 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            EntityTadpole tadpole = new EntityTadpole(world);
            double half = 0.2D;
            double x = pos.getX() + Math.max(half, Math.min(1.0D - half, random.nextDouble()));
            double z = pos.getZ() + Math.max(half, Math.min(1.0D - half, random.nextDouble()));
            tadpole.setLocationAndAngles(x, pos.getY() - 0.5D, z, 1 + random.nextInt(360), 0.0F);
            tadpole.enablePersistence();
            world.spawnEntity(tadpole);
        }
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (entity instanceof EntityFallingBlock) world.destroyBlock(pos, false);
    }
}

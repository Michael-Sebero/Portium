package com.michaelsebero.portium.block.caves;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Amethyst buds and the amethyst cluster (1.17): crystals on the face of a block, giving light. A cluster drops four
 * shards to a pickaxe (more with fortune) and two otherwise; buds drop only themselves, with silk touch.
 */
public class BlockAmethystCluster extends Block {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    private final boolean cluster;
    private final Supplier<Item> shard;
    private final AxisAlignedBB[] boxes = new AxisAlignedBB[6];

    /** {@code height} and {@code offset} in pixels, as 1.17's AmethystClusterBlock takes them. */
    public BlockAmethystCluster(int height, int offset, int light, SoundType sound, boolean cluster, Supplier<Item> shard) {
        super(Material.GLASS, MapColor.PURPLE);
        this.cluster = cluster;
        this.shard = shard;
        this.setHardness(1.5F).setResistance(1.5F * 5.0F / 3.0F);
        this.setSoundType(sound);
        this.setLightLevel(light / 15.0F);
        this.setHarvestLevel("pickaxe", 0);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
        double h = height / 16.0, o = offset / 16.0;
        this.boxes[EnumFacing.UP.getIndex()] = new AxisAlignedBB(o, 0, o, 1 - o, h, 1 - o);
        this.boxes[EnumFacing.DOWN.getIndex()] = new AxisAlignedBB(o, 1 - h, o, 1 - o, 1, 1 - o);
        this.boxes[EnumFacing.NORTH.getIndex()] = new AxisAlignedBB(o, o, 1 - h, 1 - o, 1 - o, 1);
        this.boxes[EnumFacing.SOUTH.getIndex()] = new AxisAlignedBB(o, o, 0, 1 - o, 1 - o, h);
        this.boxes[EnumFacing.EAST.getIndex()] = new AxisAlignedBB(0, o, o, h, 1 - o, 1 - o);
        this.boxes[EnumFacing.WEST.getIndex()] = new AxisAlignedBB(1 - h, o, o, 1, 1 - o, 1 - o);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.boxes[state.getValue(FACING).getIndex()];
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
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    /** Whether the block behind a crystal facing {@code facing} at {@code pos} has a solid face for it. */
    private static boolean supported(World world, BlockPos pos, EnumFacing facing) {
        BlockPos behind = pos.offset(facing.getOpposite());
        return world.getBlockState(behind).getBlockFaceShape(world, behind, facing) == BlockFaceShape.SOLID;
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockOnSide(world, pos, side) && supported(world, pos, side);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        return this.getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!supported(world, pos, state.getValue(FACING))) {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (!this.cluster) return;
        EntityPlayer player = this.harvesters.get();
        ItemStack tool = player == null ? ItemStack.EMPTY : player.getHeldItemMainhand();
        boolean pickaxe = !tool.isEmpty() && tool.getItem().getToolClasses(tool).contains("pickaxe");
        Random random = world instanceof World ? ((World) world).rand : RANDOM;
        drops.add(new ItemStack(this.shard.get(), pickaxe ? BlockModernOre.oreDrops(4, fortune, random) : 2));
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return this.cluster ? this.shard.get() : Items.AIR;
    }

    @Override
    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, @Nullable EntityPlayer player) {
        return true;
    }

    @Override
    public boolean canHarvestBlock(IBlockAccess world, BlockPos pos, EntityPlayer player) {
        // Material.GLASS needs no tool; 1.17 drops the cluster's shards to any hand (fewer without a pickaxe).
        return true;
    }
}

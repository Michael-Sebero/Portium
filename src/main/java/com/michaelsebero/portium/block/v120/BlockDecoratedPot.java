package com.michaelsebero.portium.block.v120;

import java.util.Random;

import com.michaelsebero.portium.init.PortiumSoundTypes;

import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * The decorated pot (1.20.1): four faces of brick or sherds, drawn by its tile entity. Broken with a tool (#breaks_
 * decorated_pots, not silk touch) it cracks into its sherds and bricks; otherwise it drops itself with its faces.
 */
public class BlockDecoratedPot extends BlockContainer {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyBool CRACKED = PropertyBool.create("cracked");
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(1 / 16.0, 0, 1 / 16.0, 15 / 16.0, 1, 15 / 16.0);

    public BlockDecoratedPot() {
        super(Material.ROCK, MapColor.RED_STAINED_HARDENED_CLAY);
        this.setHardness(0.0F);
        this.setSoundType(PortiumSoundTypes.DECORATED_POT);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(CRACKED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, CRACKED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3)).withProperty(CRACKED, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(CRACKED) ? 4 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing());
    }

    @Override
    public SoundType getSoundType(IBlockState state, World world, BlockPos pos, Entity entity) {
        return state.getValue(CRACKED) ? PortiumSoundTypes.DECORATED_POT_CRACKED : PortiumSoundTypes.DECORATED_POT;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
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

    /** #breaks_decorated_pots: 1.20's tools (swords, axes, pickaxes, shovels, hoes, the trident). */
    public static boolean breaksPots(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ItemTool || item instanceof ItemSword || item instanceof ItemHoe
                || item.getRegistryName() != null && "trident".equals(item.getRegistryName().getPath());
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        // DecoratedPotBlock.playerWillDestroy: a tool cracks it. Kept until harvestBlock, which needs the faces.
        ItemStack held = player.getHeldItemMainhand();
        if (breaksPots(held) && EnchantmentHelper.getEnchantmentLevel(Enchantments.SILK_TOUCH, held) == 0) {
            world.setBlockState(pos, state.withProperty(CRACKED, true), 4);
        }
        if (willHarvest) return true;
        return super.removedByPlayer(state, world, pos, player, false);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity tile, ItemStack stack) {
        super.harvestBlock(world, player, pos, world.getBlockState(pos), tile, stack);
        world.setBlockToAir(pos);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        TileEntity tile = world.getTileEntity(pos);
        Item[] faces = tile instanceof TileEntityDecoratedPot ? ((TileEntityDecoratedPot) tile).faces() : DecoratedPots.load(null);
        IBlockState actual = world.getBlockState(pos).getBlock() == this ? world.getBlockState(pos) : state;
        if (actual.getValue(CRACKED)) {
            for (Item item : faces) drops.add(new ItemStack(item));
        } else {
            drops.add(DecoratedPots.stack(Item.getItemFromBlock(this), faces));
        }
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        TileEntity tile = world.getTileEntity(pos);
        return DecoratedPots.stack(Item.getItemFromBlock(this), tile instanceof TileEntityDecoratedPot ? ((TileEntityDecoratedPot) tile).faces() : DecoratedPots.load(null));
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityDecoratedPot();
    }
}

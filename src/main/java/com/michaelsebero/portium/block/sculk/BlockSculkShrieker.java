package com.michaelsebero.portium.block.sculk;

import java.util.Random;

import javax.annotation.Nullable;

import com.michaelsebero.portium.init.PortiumSoundTypes;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * The sculk shrieker (1.19): shrieks for 90 ticks when a player steps on it or makes a sculk sensor near it click,
 * raising that player's warning level ({@link WardenSpawnTracker}). One grown by world generation can summon: when its
 * shriek ends it answers with darkness and a warden's sound, and summons a warden at the fourth warning. Half a block
 * high. Drops itself only to silk touch, else 5 experience.
 */
public class BlockSculkShrieker extends Block implements ITileEntityProvider {

    public static final PropertyBool SHRIEKING = PropertyBool.create("shrieking");
    public static final PropertyBool CAN_SUMMON = PropertyBool.create("can_summon");
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 0.5, 1);

    public BlockSculkShrieker() {
        super(Material.GROUND, MapColor.BLACK);
        this.setHardness(3.0F).setResistance(3.0F * 5.0F / 3.0F);
        this.setSoundType(PortiumSoundTypes.SCULK_SHRIEKER);
        this.setCreativeTab(net.minecraft.creativetab.CreativeTabs.REDSTONE);
        this.setDefaultState(this.blockState.getBaseState().withProperty(SHRIEKING, false).withProperty(CAN_SUMMON, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHRIEKING, CAN_SUMMON);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(SHRIEKING, (meta & 1) != 0).withProperty(CAN_SUMMON, (meta & 2) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(SHRIEKING) ? 1 : 0) | (state.getValue(CAN_SUMMON) ? 2 : 0);
    }

    /** Placed by hand, a shrieker never summons (1.19's default state). */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
        return this.getDefaultState();
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        if (world.isRemote) return;
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntitySculkShrieker) ((TileEntitySculkShrieker) tile).tryShriek(TileEntitySculkShrieker.tryGetPlayer(entity));
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!state.getValue(SHRIEKING)) return;
        world.setBlockState(pos, state.withProperty(SHRIEKING, false), 3);
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntitySculkShrieker) ((TileEntitySculkShrieker) tile).tryRespond();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && state.getValue(SHRIEKING)) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileEntitySculkShrieker) ((TileEntitySculkShrieker) tile).tryRespond();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntitySculkShrieker();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    // ---- Shape ----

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
        return face == EnumFacing.DOWN ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }

    @Override
    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.BlockRenderLayer getRenderLayer() {
        return net.minecraft.util.BlockRenderLayer.CUTOUT;
    }

    // ---- Drops ----

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    protected ItemStack getSilkTouchDrop(IBlockState state) {
        return new ItemStack(this);
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return 5;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }
}

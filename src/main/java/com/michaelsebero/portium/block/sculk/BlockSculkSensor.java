package com.michaelsebero.portium.block.sculk;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * The sculk sensor (1.17): hears vibrations within 8 blocks ({@link Vibrations}) and gives a redstone signal for 40
 * ticks, stronger the nearer the vibration, then rests a tick. A comparator reads the last vibration's frequency.
 */
public class BlockSculkSensor extends Block implements ITileEntityProvider {

    public enum Phase implements IStringSerializable {
        INACTIVE, ACTIVE, COOLDOWN;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final PropertyEnum<Phase> PHASE = PropertyEnum.create("sculk_sensor_phase", Phase.class);
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 0.5, 1);

    public BlockSculkSensor() {
        super(Material.GROUND, MapColor.CYAN);
        this.setHardness(1.5F);
        this.setSoundType(PortiumSoundTypes.SCULK_SENSOR);
        this.setLightLevel(1 / 15.0F);
        this.setCreativeTab(CreativeTabs.REDSTONE);
        this.setDefaultState(this.blockState.getBaseState().withProperty(PHASE, Phase.INACTIVE));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, PHASE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(PHASE, Phase.values()[Math.min(meta, 2)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(PHASE).ordinal();
    }

    /** SculkSensorBlock.getActiveTicks: 40 (the calibrated sensor's 10). */
    protected int activeTicks() {
        return 40;
    }

    public static boolean canActivate(IBlockState state) {
        return state.getValue(PHASE) == Phase.INACTIVE;
    }

    void activate(World world, BlockPos pos, IBlockState state, int power) {
        world.setBlockState(pos, state.withProperty(PHASE, Phase.ACTIVE), 3);
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntitySculkSensor) ((TileEntitySculkSensor) tile).setPower(power);
        world.scheduleUpdate(pos, this, this.activeTicks());
        updateNeighbours(world, pos);
        world.playSound(null, pos, PortiumSounds.BLOCK_SCULK_SENSOR_CLICKING, SoundCategory.BLOCKS, 1.0F, world.rand.nextFloat() * 0.2F + 0.8F);
    }

    private void deactivate(World world, BlockPos pos, IBlockState state) {
        world.setBlockState(pos, state.withProperty(PHASE, Phase.COOLDOWN), 3);
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntitySculkSensor) ((TileEntitySculkSensor) tile).setPower(0);
        world.scheduleUpdate(pos, this, 1);
        updateNeighbours(world, pos);
        world.playSound(null, pos, PortiumSounds.BLOCK_SCULK_SENSOR_CLICKING_STOP, SoundCategory.BLOCKS, 1.0F, world.rand.nextFloat() * 0.2F + 0.8F);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        Phase phase = state.getValue(PHASE);
        if (phase == Phase.ACTIVE) deactivate(world, pos, state);
        else if (phase == Phase.COOLDOWN) world.setBlockState(pos, state.withProperty(PHASE, Phase.INACTIVE), 3);
    }

    private void updateNeighbours(World world, BlockPos pos) {
        world.notifyNeighborsOfStateChange(pos, this, false);
        world.notifyNeighborsOfStateChange(pos.down(), this, false);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (state.getValue(PHASE) == Phase.ACTIVE) updateNeighbours(world, pos);
        super.breakBlock(world, pos, state);
    }

    // ---- Redstone ----

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    protected static int power(IBlockAccess world, BlockPos pos, IBlockState state) {
        if (state.getValue(PHASE) != Phase.ACTIVE) return 0;
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof TileEntitySculkSensor ? ((TileEntitySculkSensor) tile).power() : 0;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return power(world, pos, state);
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return side == EnumFacing.UP ? power(world, pos, state) : 0;
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        return state.getValue(PHASE) == Phase.ACTIVE && tile instanceof TileEntitySculkSensor ? ((TileEntitySculkSensor) tile).lastFrequency() : 0;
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
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return 0;
    }

    @Nullable
    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntitySculkSensor();
    }
}

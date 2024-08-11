package com.michaelsebero.portium.block.sculk;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * The calibrated sculk sensor (1.20): hears 16 blocks away; a redstone signal into its back makes it hear only the
 * vibrations of that frequency. It gives no signal out of its back, and stays active 10 ticks.
 */
public class BlockCalibratedSculkSensor extends BlockSculkSensor {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public BlockCalibratedSculkSensor() {
        this.setDefaultState(this.getDefaultState().withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, PHASE, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(PHASE, Phase.values()[Math.min(meta & 3, 2)]).withProperty(FACING, EnumFacing.byHorizontalIndex(meta >> 2));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(PHASE).ordinal() | state.getValue(FACING).getHorizontalIndex() << 2;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing());
    }

    @Override
    protected int activeTicks() {
        return 10;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return side != state.getValue(FACING) ? super.getWeakPower(state, world, pos, side) : 0;
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return side != state.getValue(FACING) ? super.getStrongPower(state, world, pos, side) : 0;
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new Tile();
    }

    /** CalibratedSculkSensorBlockEntity: a 16-block listener, filtered by the signal at its back. */
    public static class Tile extends TileEntitySculkSensor {

        @Override
        public int listenerRange() {
            return 16;
        }

        @Override
        protected boolean accepts(Vibration vibration) {
            IBlockState state = this.world.getBlockState(this.pos);
            if (!(state.getBlock() instanceof BlockCalibratedSculkSensor)) return true;
            EnumFacing back = state.getValue(FACING).getOpposite();
            int signal = this.world.getRedstonePower(this.pos.offset(back), back);
            return signal == 0 || signal == vibration.frequency;
        }
    }
}

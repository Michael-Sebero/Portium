package com.michaelsebero.portium.block.sculk;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * A sculk sensor's listener (1.17's VibrationListener with the sensor's config): takes one vibration at a time, which
 * reaches it a tick per block later, then activates the sensor with a power by distance (15 next to it, down to 1 at
 * 8 blocks). Holds the power and the last vibration's frequency.
 */
public class TileEntitySculkSensor extends TileEntity implements ITickable, VibrationListener {

    private Vibration receiving;
    /** What caused the vibration on its way (1.19 passes it on with the sensor's tendrils clicking, for shriekers). */
    @javax.annotation.Nullable
    private net.minecraft.entity.Entity receivingSource;
    private int distance;
    private int travelTicks;
    private int power;
    private int lastFrequency;

    public int power() {
        return this.power;
    }

    public int lastFrequency() {
        return this.lastFrequency;
    }

    void setPower(int power) {
        this.power = power;
        this.markDirty();
    }

    /** VibrationListener.handleGameEvent with SculkSensorBlockEntity.shouldListen. */
    public boolean hear(BlockPos from, Vibration vibration) {
        return this.hear(from, vibration, null);
    }

    @Override
    public BlockPos listenerPos() {
        return this.pos;
    }

    @Override
    public int listenerRange() {
        return Vibrations.RANGE;
    }

    @Override
    public boolean isListening() {
        return !this.isInvalid() && this.world != null;
    }

    @Override
    public boolean hear(BlockPos from, Vibration vibration, @javax.annotation.Nullable net.minecraft.entity.Entity source) {
        if (this.receiving != null || this.world == null || !vibration.sensorHears() || !this.accepts(vibration)) return false;
        IBlockState state = this.world.getBlockState(this.pos);
        if (!(state.getBlock() instanceof BlockSculkSensor) || !BlockSculkSensor.canActivate(state)) return false;
        if (from.equals(this.pos) && (vibration == Vibration.BLOCK_PLACE || vibration == Vibration.BLOCK_DESTROY)) return false;
        if (Vibrations.occluded(this.world, from, this.pos)) return false;
        this.receiving = vibration;
        this.receivingSource = source;
        this.distance = MathHelper.floor(Math.sqrt(from.distanceSq(this.pos)));
        this.travelTicks = this.distance;
        return true;
    }

    /** Whether this sensor takes the vibration at all (the calibrated sensor filters by frequency). */
    protected boolean accepts(Vibration vibration) {
        return true;
    }

    @Override
    public void update() {
        if (this.world.isRemote || this.receiving == null) return;
        if (--this.travelTicks > 0) return;
        Vibration vibration = this.receiving;
        net.minecraft.entity.Entity source = this.receivingSource;
        this.receiving = null;
        this.receivingSource = null;
        this.travelTicks = 0;
        IBlockState state = this.world.getBlockState(this.pos);
        if (state.getBlock() instanceof BlockSculkSensor && BlockSculkSensor.canActivate(state)) {
            this.lastFrequency = vibration.frequency;
            ((BlockSculkSensor) state.getBlock()).activate(this.world, this.pos, state, this.powerFor(this.distance, this.listenerRange()));
            Vibrations.emit(this.world, this.pos, Vibration.SCULK_SENSOR_TENDRILS_CLICKING, source);
        }
    }

    /** SculkSensorBlockEntity.getRedstoneStrengthForDistance. */
    public static int powerFor(int distance) {
        return powerFor(distance, Vibrations.RANGE);
    }

    public static int powerFor(int distance, int range) {
        return Math.max(1, 15 - MathHelper.floor(distance / (double) range * 15.0));
    }

    @Override
    public void onLoad() {
        Vibrations.add(this.world, this);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (this.world != null) Vibrations.remove(this.world, this);
    }

    @Override
    public void onChunkUnload() {
        Vibrations.remove(this.world, this);
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.power = tag.getInteger("power");
        this.lastFrequency = tag.getInteger("last_vibration_frequency");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("power", this.power);
        tag.setInteger("last_vibration_frequency", this.lastFrequency);
        return tag;
    }
}

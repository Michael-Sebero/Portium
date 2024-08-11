package com.michaelsebero.portium.block.sculk;

import java.util.OptionalInt;

import javax.annotation.Nullable;

import com.michaelsebero.portium.entity.monster.EntityWarden;
import com.michaelsebero.portium.init.PortiumSounds;
import com.michaelsebero.portium.world.PortiumGameRules;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

/**
 * SculkShriekerBlockEntity: hears the sculk sensors within 8 blocks clicking because of a player, shrieks, and keeps
 * the warning level it raised, to answer with when the shriek ends.
 */
public class TileEntitySculkShrieker extends TileEntity implements ITickable, VibrationListener {

    private static final int RANGE = 8;
    private int warningLevel;
    /** A vibration on its way: its source player and the ticks left (1.19 delays it by the distance). */
    @Nullable
    private EntityPlayerMP pendingPlayer;
    private int pendingTicks;

    public int warningLevel() {
        return this.warningLevel;
    }

    @Override
    public BlockPos listenerPos() {
        return this.pos;
    }

    @Override
    public int listenerRange() {
        return RANGE;
    }

    @Override
    public boolean isListening() {
        return !this.isInvalid() && this.world != null;
    }

    @Override
    public boolean hear(BlockPos from, Vibration vibration, @Nullable Entity source) {
        if (vibration != Vibration.SCULK_SENSOR_TENDRILS_CLICKING || this.pendingPlayer != null || this.isShrieking()) return false;
        EntityPlayerMP player = tryGetPlayer(source);
        if (player == null || Vibrations.occluded(this.world, from, this.pos)) return false;
        this.pendingPlayer = player;
        this.pendingTicks = MathHelper.floor(Math.sqrt(from.distanceSq(this.pos)));
        return true;
    }

    @Override
    public void update() {
        if (this.world.isRemote) return;
        if (this.pendingPlayer != null && --this.pendingTicks <= 0) {
            EntityPlayerMP player = this.pendingPlayer;
            this.pendingPlayer = null;
            this.tryShriek(player);
        }
        // stepOn: 1.19 calls it for sneaking players too, which 1.12's onEntityWalk leaves out.
        if ((this.world.getTotalWorldTime() + this.pos.hashCode()) % 4 == 0 && !this.isShrieking()) {
            EntityPlayer near = this.world.getClosestPlayer(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5, 2.0, false);
            if (near != null && near.isSneaking() && near.onGround) {
                AxisAlignedBB top = new AxisAlignedBB(this.pos.getX(), this.pos.getY() + 0.45, this.pos.getZ(), this.pos.getX() + 1, this.pos.getY() + 0.75, this.pos.getZ() + 1);
                if (near.getEntityBoundingBox().intersects(top)) this.tryShriek(tryGetPlayer(near));
            }
        }
    }

    private boolean isShrieking() {
        IBlockState state = this.world.getBlockState(this.pos);
        return state.getBlock() instanceof BlockSculkShrieker && state.getValue(BlockSculkShrieker.SHRIEKING);
    }

    /** SculkShriekerBlockEntity.tryGetPlayer: the player behind an entity (itself, its rider, a projectile's shooter, an item's thrower). */
    @Nullable
    public static EntityPlayerMP tryGetPlayer(@Nullable Entity entity) {
        if (entity instanceof EntityPlayerMP) return (EntityPlayerMP) entity;
        if (entity == null) return null;
        if (entity.getControllingPassenger() instanceof EntityPlayerMP) return (EntityPlayerMP) entity.getControllingPassenger();
        Entity owner = Vibrations.owner(entity);
        if (owner instanceof EntityPlayerMP) return (EntityPlayerMP) owner;
        if (entity instanceof EntityItem && ((EntityItem) entity).getThrower() != null) {
            EntityPlayer thrower = entity.world.getPlayerEntityByName(((EntityItem) entity).getThrower());
            if (thrower instanceof EntityPlayerMP) return (EntityPlayerMP) thrower;
        }
        return null;
    }

    public void tryShriek(@Nullable EntityPlayerMP player) {
        if (player == null || player.isSpectator()) return;
        IBlockState state = this.world.getBlockState(this.pos);
        if (!(state.getBlock() instanceof BlockSculkShrieker) || state.getValue(BlockSculkShrieker.SHRIEKING)) return;
        this.warningLevel = 0;
        if (!this.canRespond() || this.tryToWarn(player)) this.shriek(player);
    }

    private boolean tryToWarn(EntityPlayerMP player) {
        OptionalInt level = WardenSpawnTracker.tryWarn(this.world, this.pos, player);
        level.ifPresent(l -> this.warningLevel = l);
        return level.isPresent();
    }

    private void shriek(@Nullable Entity source) {
        IBlockState state = this.world.getBlockState(this.pos);
        this.world.setBlockState(this.pos, state.withProperty(BlockSculkShrieker.SHRIEKING, true), 2);
        this.world.scheduleUpdate(this.pos, state.getBlock(), 90);
        // Level event 3007: the shriek's sound (its rising particles are 1.19's own, which 1.12 lacks).
        this.world.playSound(null, this.pos, PortiumSounds.BLOCK_SCULK_SHRIEKER_SHRIEK, SoundCategory.BLOCKS, 2.0F, 0.6F + this.world.rand.nextFloat() * 0.4F);
        Vibrations.emit(this.world, this.pos, Vibration.SHRIEK, source);
        this.markDirty();
    }

    private boolean canRespond() {
        IBlockState state = this.world.getBlockState(this.pos);
        return state.getBlock() instanceof BlockSculkShrieker && state.getValue(BlockSculkShrieker.CAN_SUMMON)
                && this.world.getDifficulty() != EnumDifficulty.PEACEFUL && PortiumGameRules.get(this.world, PortiumGameRules.DO_WARDEN_SPAWNING, true);
    }

    public void tryRespond() {
        if (!this.canRespond() || this.warningLevel <= 0) return;
        if (!this.trySummonWarden()) this.playWardenReplySound();
        EntityWarden.applyDarknessAround(this.world, new Vec3d(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5), null, 40);
    }

    private void playWardenReplySound() {
        SoundEvent sound;
        switch (this.warningLevel) {
            case 1: sound = PortiumSounds.ENTITY_WARDEN_NEARBY_CLOSE; break;
            case 2: sound = PortiumSounds.ENTITY_WARDEN_NEARBY_CLOSER; break;
            case 3: sound = PortiumSounds.ENTITY_WARDEN_NEARBY_CLOSEST; break;
            case 4: sound = PortiumSounds.ENTITY_WARDEN_LISTENING_ANGRY; break;
            default: return;
        }
        int x = this.pos.getX() + MathHelper.getInt(this.world.rand, -10, 10);
        int y = this.pos.getY() + MathHelper.getInt(this.world.rand, -10, 10);
        int z = this.pos.getZ() + MathHelper.getInt(this.world.rand, -10, 10);
        this.world.playSound(null, x, y, z, sound, SoundCategory.HOSTILE, 5.0F, 1.0F);
    }

    private boolean trySummonWarden() {
        return this.warningLevel >= WardenSpawnTracker.MAX_WARNING_LEVEL && EntityWarden.trySummon(this.world, this.pos, 20, 5, 6) != null;
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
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
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.warningLevel = tag.getInteger("warning_level");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("warning_level", this.warningLevel);
        return tag;
    }

}

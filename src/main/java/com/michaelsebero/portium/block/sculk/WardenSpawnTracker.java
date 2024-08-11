package com.michaelsebero.portium.block.sculk;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import com.michaelsebero.portium.entity.monster.EntityWarden;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * 1.19's WardenSpawnTracker: each player's warning level (0 to 4), raised by shriekers at most once every 10 seconds
 * and shared with the players near, falling by one every 10 minutes. Kept in the player's persisted data, which
 * outlives death as 1.19's tracker does.
 */
@Mod.EventBusSubscriber
public final class WardenSpawnTracker {

    public static final int MAX_WARNING_LEVEL = 4;
    private static final String KEY = "portium:warden_spawn_tracker";

    public int ticksSinceLastWarning;
    public int warningLevel;
    public int cooldownTicks;

    private WardenSpawnTracker(NBTTagCompound tag) {
        this.ticksSinceLastWarning = tag.getInteger("ticks_since_last_warning");
        this.warningLevel = tag.getInteger("warning_level");
        this.cooldownTicks = tag.getInteger("cooldown_ticks");
    }

    private static NBTTagCompound tag(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        return persisted;
    }

    public static WardenSpawnTracker of(EntityPlayer player) {
        return new WardenSpawnTracker(tag(player).getCompoundTag(KEY));
    }

    public void save(EntityPlayer player) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("ticks_since_last_warning", this.ticksSinceLastWarning);
        tag.setInteger("warning_level", this.warningLevel);
        tag.setInteger("cooldown_ticks", this.cooldownTicks);
        tag(player).setTag(KEY, tag);
    }

    /** ServerPlayer.tick's tracker tick, done once a second for 20 ticks' worth (nothing in it needs finer steps). */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote || event.player.ticksExisted % 20 != 0) return;
        NBTTagCompound root = tag(event.player);
        if (!root.hasKey(KEY)) return;
        WardenSpawnTracker tracker = of(event.player);
        for (int i = 0; i < 20; i++) tracker.tick();
        if (tracker.warningLevel == 0 && tracker.cooldownTicks == 0) root.removeTag(KEY);
        else tracker.save(event.player);
    }

    public void tick() {
        if (this.ticksSinceLastWarning >= 12000) {
            this.setWarningLevel(this.warningLevel - 1);
            this.ticksSinceLastWarning = 0;
        } else {
            ++this.ticksSinceLastWarning;
        }
        if (this.cooldownTicks > 0) --this.cooldownTicks;
    }

    public void setWarningLevel(int level) {
        this.warningLevel = Math.max(0, Math.min(MAX_WARNING_LEVEL, level));
    }

    private void increaseWarningLevel() {
        if (this.cooldownTicks > 0) return;
        this.ticksSinceLastWarning = 0;
        this.cooldownTicks = 200;
        this.setWarningLevel(this.warningLevel + 1);
    }

    /** WardenSpawnTracker.tryWarn: the warning level reached, or none (a warden near, or a player on cooldown). */
    public static OptionalInt tryWarn(World world, BlockPos pos, EntityPlayerMP player) {
        AxisAlignedBB box = new AxisAlignedBB(pos).grow(23.5);
        if (!world.getEntitiesWithinAABB(EntityWarden.class, box).isEmpty()) return OptionalInt.empty();
        List<EntityPlayer> players = new ArrayList<>();
        double cx = pos.getX() + 0.5, cy = pos.getY() + 0.5, cz = pos.getZ() + 0.5;
        for (EntityPlayer other : world.playerEntities) {
            if (other.isEntityAlive() && !other.isSpectator() && other.getDistanceSq(cx, cy, cz) < 16.0 * 16.0) players.add(other);
        }
        if (!players.contains(player)) players.add(player);
        List<WardenSpawnTracker> trackers = new ArrayList<>();
        for (EntityPlayer other : players) {
            WardenSpawnTracker tracker = of(other);
            if (tracker.cooldownTicks > 0) return OptionalInt.empty();
            trackers.add(tracker);
        }
        WardenSpawnTracker highest = trackers.get(0);
        for (WardenSpawnTracker tracker : trackers) if (tracker.warningLevel > highest.warningLevel) highest = tracker;
        highest.increaseWarningLevel();
        for (EntityPlayer other : players) highest.save(other);
        return OptionalInt.of(highest.warningLevel);
    }
}

package com.michaelsebero.portium.block.sculk;

import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * 1.17's vibrations without its game events: what 1.12 tells mods about (blocks placed and broken, projectiles,
 * damage, eating, containers, explosions, lightning, doors, levers and buttons used by hand), with mixins for
 * footsteps and pistons, sent to the sculk sensors within 8 blocks that wool doesn't shut off.
 */
@Mod.EventBusSubscriber
public final class Vibrations {

    public static final int RANGE = 8;
    /** The loaded listeners (sensors, shriekers, wardens) of each world, so footsteps cost nothing where there are none. */
    private static final java.util.Map<World, java.util.Set<VibrationListener>> LISTENERS = new java.util.WeakHashMap<>();

    public static void add(World world, VibrationListener listener) {
        if (!world.isRemote) LISTENERS.computeIfAbsent(world, w -> new java.util.LinkedHashSet<>()).add(listener);
    }

    public static void remove(World world, VibrationListener listener) {
        java.util.Set<VibrationListener> listeners = LISTENERS.get(world);
        if (listeners != null) listeners.remove(listener);
    }

    /** Sends a vibration from {@code pos} to the listeners in range of it (server side only). */
    public static void emit(World world, BlockPos pos, Vibration vibration, @Nullable Entity source) {
        if (world.isRemote) return;
        if (source != null) {
            if (vibration.quiet && source.isSneaking()) {
                if (source instanceof net.minecraft.entity.player.EntityPlayerMP) avoided(world, pos, (net.minecraft.entity.player.EntityPlayerMP) source);
                return;
            }
            if (source instanceof EntityPlayer && ((EntityPlayer) source).isSpectator()) return;
            // 1.19's Entity.dampensVibrations: a warden's own movements make none.
            if (source instanceof com.michaelsebero.portium.entity.monster.EntityWarden) return;
        }
        java.util.Set<VibrationListener> listeners = LISTENERS.get(world);
        if (listeners == null || listeners.isEmpty()) return;
        for (VibrationListener listener : listeners.toArray(new VibrationListener[0])) {
            if (!listener.isListening()) {
                listeners.remove(listener);
                continue;
            }
            int range = listener.listenerRange();
            if (listener.listenerPos().distanceSq(pos) > range * range) continue;
            listener.hear(pos, vibration, source);
        }
    }

    /** 1.20's avoid_vibration: a sculk sensor (not a warden or shrieker) in range would have heard it. */
    private static void avoided(World world, BlockPos pos, net.minecraft.entity.player.EntityPlayerMP player) {
        java.util.Set<VibrationListener> listeners = LISTENERS.get(world);
        if (listeners == null) return;
        for (VibrationListener listener : listeners) {
            if (!(listener instanceof TileEntitySculkSensor) || !listener.isListening()) continue;
            int range = listener.listenerRange();
            if (listener.listenerPos().distanceSq(pos) <= range * range) {
                com.michaelsebero.portium.advancements.Triggers120.AVOID_VIBRATION.fire(player);
                return;
            }
        }
    }

    /** The player or mob behind an entity: a projectile's shooter, a thrown item's thrower (1.19's projectile owner). */
    @Nullable
    public static Entity owner(@Nullable Entity entity) {
        if (entity instanceof net.minecraft.entity.projectile.EntityArrow) return ((net.minecraft.entity.projectile.EntityArrow) entity).shootingEntity;
        if (entity instanceof net.minecraft.entity.projectile.EntityThrowable) return ((net.minecraft.entity.projectile.EntityThrowable) entity).getThrower();
        if (entity instanceof net.minecraft.entity.projectile.EntityFireball) return ((net.minecraft.entity.projectile.EntityFireball) entity).shootingEntity;
        if (entity instanceof net.minecraft.entity.projectile.EntityFishHook) return ((net.minecraft.entity.projectile.EntityFishHook) entity).getAngler();
        if (entity instanceof net.minecraft.entity.item.EntityTNTPrimed) return ((net.minecraft.entity.item.EntityTNTPrimed) entity).getTntPlacedBy();
        return null;
    }

    public static void emit(Entity entity, Vibration vibration) {
        emit(entity.world, new BlockPos(entity), vibration, entity);
    }

    /** Whether a wool block lies on the line between the centres of two blocks (VibrationListener.isOccluded). */
    public static boolean occluded(World world, BlockPos from, BlockPos to) {
        Vec3d a = new Vec3d(from.getX() + 0.5, from.getY() + 0.5, from.getZ() + 0.5);
        Vec3d b = new Vec3d(to.getX() + 0.5, to.getY() + 0.5, to.getZ() + 0.5);
        int steps = MathHelper.ceil(a.distanceTo(b) * 4);
        BlockPos last = null;
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : i / (double) steps;
            BlockPos at = new BlockPos(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
            if (at.equals(last)) continue;
            last = at;
            if (world.getBlockState(at).getMaterial() == Material.CLOTH) return true;
        }
        return false;
    }

    // ---- Sources ----

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = false)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        emit(event.getWorld(), event.getPos(), Vibration.BLOCK_PLACE, event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!event.isCanceled()) emit(event.getWorld(), event.getPos(), Vibration.BLOCK_DESTROY, event.getPlayer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onImpact(ProjectileImpactEvent event) {
        if (!event.isCanceled()) emit(event.getEntity(), Vibration.PROJECTILE_LAND);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinWorldEvent event) {
        if (event.isCanceled() || event.getWorld().isRemote) return;
        Entity entity = event.getEntity();
        // Entities loaded with their chunk join too; only new ones (no ticks yet, no saved position) are events.
        if (entity.ticksExisted > 0 || entity.addedToChunk) return;
        Vibration vibration = entity instanceof EntityLightningBolt ? Vibration.LIGHTNING_STRIKE
                : entity instanceof EntityFishHook ? Vibration.FISHING_ROD_CAST
                : entity instanceof EntityTNTPrimed ? Vibration.PRIME_FUSE
                : entity instanceof IProjectile || entity instanceof EntityFireball ? Vibration.PROJECTILE_SHOOT : null;
        if (vibration != null) emit(entity, vibration);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamaged(LivingDamageEvent event) {
        if (!event.isCanceled()) emit(event.getEntityLiving(), Vibration.ENTITY_DAMAGED);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!event.isCanceled()) emit(event.getEntityLiving(), Vibration.ENTITY_KILLED);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFall(LivingFallEvent event) {
        if (!event.isCanceled() && event.getDistance() > 0.0F && !event.getEntityLiving().isInWater()) emit(event.getEntityLiving(), Vibration.HIT_GROUND);
    }

    @SubscribeEvent
    public static void onUsed(LivingEntityUseItemEvent.Finish event) {
        EnumAction action = event.getItem().getItemUseAction();
        if (action == EnumAction.EAT) emit(event.getEntityLiving(), Vibration.EAT);
        else if (action == EnumAction.DRINK) emit(event.getEntityLiving(), Vibration.DRINKING_FINISH);
    }

    @SubscribeEvent
    public static void onEquip(LivingEquipmentChangeEvent event) {
        EntityEquipmentSlot slot = event.getSlot();
        EntityLivingBase entity = event.getEntityLiving();
        // Only armour going on (1.17's EQUIP), and not the change every entity makes when it loads.
        if (slot.getSlotType() == EntityEquipmentSlot.Type.ARMOR && !event.getTo().isEmpty() && entity.ticksExisted > 1) emit(entity, Vibration.EQUIP);
    }

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getEntityPlayer().openContainer != event.getEntityPlayer().inventoryContainer) emit(event.getEntityPlayer(), Vibration.CONTAINER_OPEN);
    }

    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        emit(event.getEntityPlayer(), Vibration.CONTAINER_CLOSE);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Vec3d at = event.getExplosion().getPosition();
        emit(event.getWorld(), new BlockPos(at), Vibration.EXPLODE, event.getExplosion().getExplosivePlacedBy());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBucket(FillBucketEvent event) {
        if (event.isCanceled() || event.getTarget() == null || event.getTarget().getBlockPos() == null) return;
        boolean filling = event.getEmptyBucket().getItem() == Items.BUCKET;
        emit(event.getWorld(), event.getTarget().getBlockPos(), filling ? Vibration.FLUID_PICKUP : Vibration.FLUID_PLACE, event.getEntityPlayer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled()) return;
        boolean shears = event.getItemStack().getItem() == Items.SHEARS && event.getTarget() instanceof net.minecraftforge.common.IShearable;
        emit(event.getTarget(), shears ? Vibration.SHEAR : Vibration.MOB_INTERACT);
    }

    /** Doors, trapdoors, gates, levers and buttons used by hand; what they become is known before they change. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || event.getWorld().isRemote || event.getEntityPlayer().isSneaking() && !event.getItemStack().isEmpty()) return;
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        Vibration vibration = null;
        if (block instanceof BlockDoor && state.getMaterial() != Material.IRON) {
            IBlockState lower = state.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.LOWER ? state : world.getBlockState(pos.down());
            if (lower.getBlock() == block) vibration = lower.getValue(BlockDoor.OPEN) ? Vibration.BLOCK_CLOSE : Vibration.BLOCK_OPEN;
        } else if (block instanceof BlockTrapDoor && state.getMaterial() != Material.IRON) {
            vibration = state.getValue(BlockTrapDoor.OPEN) ? Vibration.BLOCK_CLOSE : Vibration.BLOCK_OPEN;
        } else if (block instanceof BlockFenceGate) {
            vibration = state.getValue(BlockFenceGate.OPEN) ? Vibration.BLOCK_CLOSE : Vibration.BLOCK_OPEN;
        } else if (block instanceof BlockLever) {
            vibration = state.getValue(BlockLever.POWERED) ? Vibration.BLOCK_UNSWITCH : Vibration.BLOCK_SWITCH;
        } else if (block instanceof BlockButton && !state.getValue(BlockButton.POWERED)) {
            vibration = Vibration.BLOCK_PRESS;
        }
        if (vibration != null) emit(world, pos, vibration, event.getEntityPlayer());
    }

    private Vibrations() {}
}

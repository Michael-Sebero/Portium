package com.michaelsebero.portium.advancements;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.entity.ICrossbowArrow;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** The 1.14+ advancement triggers that follow Forge's events: items used on blocks, mobs interacted with, crossbow kills. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class ModernTriggerEvents {

    /** Who each crossbow arrow has killed so far (a piercing arrow can kill several). */
    private static final Map<EntityArrow, List<Entity>> KILLS = new WeakHashMap<>();

    /** As 1.14: after the use, so a block's new state counts (a respawn anchor's fourth charge). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || !(event.getEntityPlayer() instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
        ItemStack used = event.getItemStack().copy();
        BlockPos pos = event.getPos();
        // addScheduledTask would run it now (this is the server thread): the next tick is after the use.
        later(() -> ModernTriggers116.ITEM_USED_ON_BLOCK.trigger(player, used, null, pos, null, 0.0F, null));
        // 1.20's item_used_on_block sees the block as it was: honeycomb's and axes' uses trigger it before changing it.
        Triggers120.ITEM_USED_ON_BLOCK.fire(new Triggers120.Event(player).item(used).block(pos, event.getWorld().getBlockState(pos)));
    }

    private static final List<Runnable> NEXT_TICK = new ArrayList<>();

    /** Runs at the end of this server tick. */
    public static void later(Runnable task) {
        synchronized (NEXT_TICK) {
            NEXT_TICK.add(task);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        List<Runnable> tasks;
        synchronized (NEXT_TICK) {
            if (NEXT_TICK.isEmpty()) return;
            tasks = new ArrayList<>(NEXT_TICK);
            NEXT_TICK.clear();
        }
        for (Runnable task : tasks) task.run();
    }

    /** Where each player started falling, and entered lava on a vehicle (1.20's ServerPlayer). */
    private static final Map<EntityPlayerMP, Vec3d> FALL_START = new WeakHashMap<>();
    private static final Map<EntityPlayerMP, Vec3d> LAVA_START = new WeakHashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        Vec3d here = new Vec3d(player.posX, player.posY, player.posZ);
        // trackStartFallingPosition and resetFallDistance's fall_from_height.
        Vec3d fallStart = FALL_START.get(player);
        if (player.fallDistance > 0.0F) {
            if (fallStart == null) FALL_START.put(player, here);
        } else if (fallStart != null) {
            FALL_START.remove(player);
            if (player.getHealth() > 0.0F) Triggers120.FALL_FROM_HEIGHT.fire(new Triggers120.Event(player).start(fallStart));
        }
        // trackEnteredOrExitedLavaOnVehicle.
        Entity vehicle = player.getRidingEntity();
        boolean inLava = vehicle != null && vehicle.isInLava();
        Vec3d lavaStart = LAVA_START.get(player);
        if (inLava) {
            if (lavaStart == null) LAVA_START.put(player, here);
            else Triggers120.RIDE_ENTITY_IN_LAVA.fire(new Triggers120.Event(player).start(lavaStart));
        } else if (lavaStart != null) {
            LAVA_START.remove(player);
        }
        if (player.ticksExisted % 20 == 0) Triggers120.LOCATION.fire(player);
    }

    @SubscribeEvent
    public static void onUsingItem(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) Triggers120.USING_ITEM.fire(new Triggers120.Event((EntityPlayerMP) event.getEntityLiving()).item(event.getItem()));
    }

    /** 1.20's started_riding comes once the player sits in the vehicle. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMount(EntityMountEvent event) {
        if (event.isCanceled() || !event.isMounting() || !(event.getEntityMounting() instanceof EntityPlayerMP) || event.getWorldObj().isRemote) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityMounting();
        later(() -> {
            if (player.getRidingEntity() == event.getEntityBeingMounted()) Triggers120.STARTED_RIDING.fire(player);
        });
    }

    /** thrown_item_picked_up_by_player: items an allay threw know their thrower. */
    @SubscribeEvent
    public static void onPickup(net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemPickupEvent event) {
        if (!(event.player instanceof EntityPlayerMP) || !(event.player.world instanceof net.minecraft.world.WorldServer)) return;
        net.minecraft.nbt.NBTTagCompound data = event.getOriginalEntity().getEntityData();
        if (!data.hasUniqueId(com.michaelsebero.portium.entity.passive.EntityAllay.THROWER_KEY)) return;
        Entity thrower = ((net.minecraft.world.WorldServer) event.player.world).getEntityFromUuid(
                data.getUniqueId(com.michaelsebero.portium.entity.passive.EntityAllay.THROWER_KEY));
        Triggers120.THROWN_ITEM_PICKED_UP_BY_PLAYER.fire(new Triggers120.Event((EntityPlayerMP) event.player).item(event.getStack()).entity(thrower));
    }

    /** recipe_crafted at a crafting table (1.20's ResultSlot), with the recipe's 1.20 id. */
    @SubscribeEvent
    public static void onCrafted(net.minecraftforge.fml.common.gameevent.PlayerEvent.ItemCraftedEvent event) {
        if (!(event.player instanceof EntityPlayerMP) || !(event.craftMatrix instanceof net.minecraft.inventory.InventoryCrafting)) return;
        net.minecraft.item.crafting.IRecipe recipe = net.minecraft.item.crafting.CraftingManager.findMatchingRecipe(
                (net.minecraft.inventory.InventoryCrafting) event.craftMatrix, event.player.world);
        if (recipe == null || recipe.getRegistryName() == null) return;
        List<ItemStack> ingredients = new ArrayList<>();
        for (int slot = 0; slot < event.craftMatrix.getSizeInventory(); slot++) {
            ItemStack stack = event.craftMatrix.getStackInSlot(slot);
            if (!stack.isEmpty()) ingredients.add(stack.copy());
        }
        recipeCrafted((EntityPlayerMP) event.player, recipe.getRegistryName(), ingredients);
    }

    /** A recipe's 1.20 id: Portium's recipes for 1.13+ things are named as vanilla's. */
    public static void recipeCrafted(EntityPlayerMP player, net.minecraft.util.ResourceLocation id, List<ItemStack> ingredients) {
        String name = com.michaelsebero.portium.Tags.MOD_ID.equals(id.getNamespace()) ? "minecraft:" + id.getPath() : id.toString();
        Triggers120.RECIPE_CRAFTED.fire(new Triggers120.Event(player).recipe(name, ingredients));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || !(event.getEntityPlayer() instanceof EntityPlayerMP)) return;
        ModernTriggers116.INTERACTED_WITH_ENTITY.trigger((EntityPlayerMP) event.getEntityPlayer(), event.getItemStack().copy(), event.getTarget(), null,
                null, 0.0F, null);
        Triggers120.PLAYER_INTERACTED_WITH_ENTITY.fire(new Triggers120.Event((EntityPlayerMP) event.getEntityPlayer()).item(event.getItemStack().copy())
                .entity(event.getTarget()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        Entity source = event.getSource().getImmediateSource();
        if (!(source instanceof EntityArrow) || !(source instanceof ICrossbowArrow) || !((ICrossbowArrow) source).portium$isShotFromCrossbow()) return;
        Entity shooter = ((EntityArrow) source).shootingEntity;
        if (!(shooter instanceof EntityPlayerMP)) return;
        List<Entity> killed = KILLS.computeIfAbsent((EntityArrow) source, key -> new ArrayList<>());
        killed.add(event.getEntityLiving());
        ModernTriggers116.KILLED_BY_CROSSBOW.trigger((EntityPlayerMP) shooter, new ArrayList<>(killed));
    }

    private ModernTriggerEvents() {}
}

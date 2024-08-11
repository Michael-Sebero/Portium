package com.michaelsebero.portium.mods116.shim;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.WeakHashMap;

/** Forge 1.16's entity and event hooks in the shape Forge 1.12 has them. */
public final class ForgeHooksShims116 {

    private ForgeHooksShims116() {}

    /** 1.16's {@code new ChunkSection(y)}: 1.12's section at that height, with sky light (as an overworld section has). */
    public static net.minecraft.world.chunk.storage.ExtendedBlockStorage section(int y) {
        return new net.minecraft.world.chunk.storage.ExtendedBlockStorage(y, true);
    }

    /** A section's sky light flag from its height (always kept: as an overworld section). */
    public static boolean withSkyLight(int y) {
        return true;
    }

    /** Forge 1.16's {@code new BackgroundDrawnEvent(screen, matrices)}: 1.12's, without the stack. */
    public static net.minecraftforge.client.event.GuiScreenEvent.BackgroundDrawnEvent backgroundDrawn(net.minecraft.client.gui.GuiScreen screen, Object matrices) {
        return new net.minecraftforge.client.event.GuiScreenEvent.BackgroundDrawnEvent(screen);
    }

    /** Forge 1.16's {@code buffer.writeItemStack(stack, limitedTag)}: 1.12 sends a stack's whole tag. */
    public static net.minecraft.network.PacketBuffer writeItemStack(net.minecraft.network.PacketBuffer buffer, ItemStack stack, boolean limitedTag) {
        return buffer.writeItemStack(stack);
    }

    /** Forge 1.16's {@code onCropsGrowPost(world, pos, state)}: 1.12's takes the state before and after. */
    public static void onCropsGrowPost(net.minecraft.world.World world, BlockPos pos, net.minecraft.block.state.IBlockState state) {
        ForgeHooks.onCropsGrowPost(world, pos, state, world.getBlockState(pos));
    }

    /** Forge 1.16's {@code state.isLadder(world, pos, entity)}: 1.12's block's. */
    public static boolean isLadder(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos, EntityLivingBase entity) {
        return state.getBlock().isLadder(state, world, pos, entity);
    }

    /** Forge 1.16's brewing recipe input and ingredient, which are ingredients; 1.12's are stacks. */
    public static net.minecraft.item.crafting.Ingredient brewingInput(net.minecraftforge.common.brewing.AbstractBrewingRecipe<?> recipe) {
        return net.minecraft.item.crafting.Ingredient.fromStacks(recipe.getInput());
    }

    @SuppressWarnings("unchecked")
    public static net.minecraft.item.crafting.Ingredient brewingIngredient(net.minecraftforge.common.brewing.AbstractBrewingRecipe<?> recipe) {
        Object ingredient = recipe.getIngredient();
        if (ingredient instanceof net.minecraft.item.crafting.Ingredient) return (net.minecraft.item.crafting.Ingredient) ingredient;
        if (ingredient instanceof ItemStack) return net.minecraft.item.crafting.Ingredient.fromStacks((ItemStack) ingredient);
        if (ingredient instanceof java.util.List) return net.minecraft.item.crafting.Ingredient.fromStacks(((java.util.List<ItemStack>) ingredient).toArray(new ItemStack[0]));
        return net.minecraft.item.crafting.Ingredient.EMPTY;
    }

    /** The collections 1.16 code gave entities to capture drops into, until it asks for them back. */
    private static final Map<Entity, Collection<EntityItem>> CAPTURING = new WeakHashMap<>();

    /**
     * Forge 1.16's {@code entity.captureDrops(collection)}: drops go into the collection from now (null: stop), and
     * the collection given before is returned, holding what was dropped meanwhile (Create's Deployer keeps its
     * drops so). Forge 1.12 captures into the entity's own list, which is moved into that collection here.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Nullable
    public static Collection captureDrops(Entity entity, @Nullable Collection value) {
        Collection<EntityItem> previous;
        synchronized (CAPTURING) {
            previous = CAPTURING.remove(entity);
            if (value != null) CAPTURING.put(entity, value);
        }
        if (previous != null && entity.capturedDrops != null) previous.addAll(entity.capturedDrops);
        if (entity.capturedDrops != null) entity.capturedDrops.clear();
        entity.captureDrops = value != null;
        return previous;
    }

    /** Forge 1.16's {@code entity.captureDrops()}: what's being captured into, or null. */
    @SuppressWarnings("rawtypes")
    @Nullable
    public static Collection capturedDrops(Entity entity) {
        synchronized (CAPTURING) {
            Collection<EntityItem> into = CAPTURING.get(entity);
            if (into == null) return entity.captureDrops ? entity.capturedDrops : null;
            into.addAll(entity.capturedDrops);
            entity.capturedDrops.clear();
            return into;
        }
    }

    /** Forge 1.16's {@code curePotionEffects(curativeItem)}, which tells whether anything was cured; 1.12's doesn't. */
    public static boolean curePotionEffects(EntityLivingBase entity, ItemStack curative) {
        Collection<PotionEffect> before = new ArrayList<>(entity.getActivePotionEffects());
        entity.curePotionEffects(curative);
        return entity.getActivePotionEffects().size() != before.size();
    }

    /** Forge 1.16's {@code onBlockPlace(entity, snapshot, face)}: whether placing was cancelled (1.12's returns the event). */
    public static boolean onBlockPlace(@Nullable Entity entity, BlockSnapshot snapshot, EnumFacing face) {
        return ForgeEventFactory.onBlockPlace(entity, snapshot, face).isCanceled();
    }

    /** Forge 1.16's {@code onLeftClickBlock(player, pos, face)}: 1.12's, hitting the block's centre. */
    public static PlayerInteractEvent.LeftClickBlock onLeftClickBlock(EntityPlayer player, BlockPos pos, EnumFacing face) {
        return ForgeHooks.onLeftClickBlock(player, pos, face, new Vec3d(pos).add(0.5, 0.5, 0.5));
    }

    /** Forge 1.16's {@code isActivatorRail()} on a powered rail (1.12 keeps it in a private field, the same in both). */
    public static boolean isActivatorRail(net.minecraft.block.BlockRailPowered rail) {
        return rail == net.minecraft.init.Blocks.ACTIVATOR_RAIL;
    }

    /** 1.16's {@code ListNBT.addAll(tags)} (a Java list's): each that fits, as 1.12 appends them. */
    public static boolean addAll(net.minecraft.nbt.NBTTagList list, Collection<?> tags) {
        boolean changed = false;
        for (Object tag : tags) changed |= NbtShims116.add(list, tag);
        return changed;
    }

    /** Forge 1.16's {@code state.canDropFromExplosion(world, pos, explosion)}: the block's, as 1.12 asks it. */
    public static boolean canDropFromExplosion(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world,
                                               net.minecraft.util.math.BlockPos pos, net.minecraft.world.Explosion explosion) {
        return state.getBlock().canDropFromExplosion(explosion);
    }

    /** Forge 1.16's {@code state.onBlockExploded(world, pos, explosion)}: the block's. */
    public static void onBlockExploded(net.minecraft.block.state.IBlockState state, net.minecraft.world.World world,
                                       net.minecraft.util.math.BlockPos pos, net.minecraft.world.Explosion explosion) {
        state.getBlock().onBlockExploded(world, pos, explosion);
    }

    /** Forge 1.16's {@code state.canEntityDestroy(world, pos, entity)}: the block's. */
    public static boolean canEntityDestroy(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world,
                                           net.minecraft.util.math.BlockPos pos, Entity entity) {
        return state.getBlock().canEntityDestroy(state, world, pos, entity);
    }

    /** Forge 1.16's {@code explosion.getExploder()}: 1.12 keeps it private. */
    @Nullable
    public static Entity exploder(net.minecraft.world.Explosion explosion) {
        return net.minecraftforge.fml.common.ObfuscationReflectionHelper.getPrivateValue(net.minecraft.world.Explosion.class, explosion, "field_77283_e");
    }

    /** Forge 1.16's {@code ProjectileHelper.getWeaponHoldingHand(mob, isWeapon)}: the main hand unless only the off hand holds one. */
    public static net.minecraft.util.EnumHand weaponHoldingHand(net.minecraft.entity.EntityLivingBase mob, java.util.function.Predicate<Object> isWeapon) {
        return isWeapon.test(mob.getHeldItemMainhand().getItem()) ? net.minecraft.util.EnumHand.MAIN_HAND : net.minecraft.util.EnumHand.OFF_HAND;
    }

    /** Forge 1.16's {@code bow.customArrow(arrow)}: 1.12 Forge's {@code customizeArrow}. */
    public static net.minecraft.entity.projectile.EntityArrow customArrow(Object bow, net.minecraft.entity.projectile.EntityArrow arrow) {
        if (bow instanceof net.minecraft.item.ItemBow) return ((net.minecraft.item.ItemBow) bow).customizeArrow(arrow);
        // 1.16's own bow class (and mods' bows extending it, Botania's) keeps Forge 1.16's customArrow: called as it is.
        try {
            java.lang.reflect.Method own = CUSTOM_ARROW.get(bow.getClass());
            return own == null ? arrow : (net.minecraft.entity.projectile.EntityArrow) own.invoke(bow, arrow);
        } catch (ReflectiveOperationException | ClassCastException e) {
            return arrow;
        }
    }

    private static final ClassValue<java.lang.reflect.Method> CUSTOM_ARROW = new ClassValue<java.lang.reflect.Method>() {
        @Override
        protected java.lang.reflect.Method computeValue(Class<?> type) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                for (java.lang.reflect.Method method : c.getDeclaredMethods()) {
                    if ("customArrow".equals(method.getName()) && method.getParameterCount() == 1
                            && net.minecraft.entity.projectile.EntityArrow.class.isAssignableFrom(method.getParameterTypes()[0])) {
                        method.setAccessible(true);
                        return method;
                    }
                }
            }
            return null;
        }
    };

    /** Forge 1.16's living-conversion events (a mob turning into another), which 1.12 Forge hasn't: conversions go ahead. */
    public static boolean canLivingConvert(net.minecraft.entity.EntityLivingBase entity, Object type, java.util.function.Consumer<Integer> timer) {
        return true;
    }

    public static void onLivingConvert(net.minecraft.entity.EntityLivingBase entity, net.minecraft.entity.EntityLivingBase outcome) {}

    /** Forge 1.16's {@code ForgeHooks.canEntityDestroy}: mob griefing on, the block lets the mob break it, and no listener refuses. */
    public static boolean canEntityDestroy(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos, net.minecraft.entity.EntityLivingBase entity) {
        net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
        return net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(world, entity) && state.getBlock().canEntityDestroy(state, world, pos, entity)
                && net.minecraftforge.event.ForgeEventFactory.onEntityDestroyBlock(entity, pos, state);
    }

    @SuppressWarnings("unchecked")
    private static java.util.Set<net.minecraft.item.Item> chickenFoodSet() {
        try {
            java.lang.reflect.Field field = net.minecraftforge.fml.common.ObfuscationReflectionHelper.findField(net.minecraft.entity.passive.EntityChicken.class, "field_184761_bD");
            return (java.util.Set<net.minecraft.item.Item>) field.get(null);
        } catch (RuntimeException | IllegalAccessException e) {
            throw new IllegalStateException("1.12's chicken has no food set", e);
        }
    }

    /** 1.16's {@code ChickenEntity.FOOD_ITEMS}: 1.12's chicken's foods as an ingredient. */
    public static net.minecraft.item.crafting.Ingredient chickenFood() {
        java.util.Set<net.minecraft.item.Item> items = chickenFoodSet();
        return net.minecraft.item.crafting.Ingredient.fromItems(items.toArray(new net.minecraft.item.Item[0]));
    }

    /** Setting 1.16's {@code ChickenEntity.FOOD_ITEMS}: 1.12's chicken's foods become the ingredient's items (the same set its tempt tasks hold). */
    public static void setChickenFood(net.minecraft.item.crafting.Ingredient food) {
        java.util.Set<net.minecraft.item.Item> items = chickenFoodSet();
        java.util.Set<net.minecraft.item.Item> wanted = new java.util.HashSet<>();
        for (net.minecraft.item.ItemStack stack : food.getMatchingStacks()) if (!stack.isEmpty()) wanted.add(stack.getItem());
        if (wanted.isEmpty()) return;
        items.retainAll(wanted);
        items.addAll(wanted);
    }

    private static net.minecraft.item.crafting.Ingredient horseFood;

    /** 1.16's {@code AbstractHorseEntity.FOOD_ITEMS}: 1.16's foods, or what a mod set. */
    public static net.minecraft.item.crafting.Ingredient horseFood() {
        if (horseFood == null) {
            horseFood = net.minecraft.item.crafting.Ingredient.fromItems(net.minecraft.init.Items.WHEAT, net.minecraft.init.Items.SUGAR,
                    net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.HAY_BLOCK), net.minecraft.init.Items.APPLE,
                    net.minecraft.init.Items.GOLDEN_CARROT, net.minecraft.init.Items.GOLDEN_APPLE);
        }
        return horseFood;
    }

    /** Setting 1.16's {@code AbstractHorseEntity.FOOD_ITEMS}: kept (1.12's horses' foods are fixed in their code). */
    public static void setHorseFood(net.minecraft.item.crafting.Ingredient food) {
        horseFood = food;
    }

    /** Forge 1.16's {@code onApplyBonemeal} (no hand): 1.12's, with the hand that holds the stack, if either does. */
    public static int onApplyBonemeal(net.minecraft.entity.player.EntityPlayer player, net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
            net.minecraft.block.state.IBlockState state, net.minecraft.item.ItemStack stack) {
        net.minecraft.util.EnumHand hand = null;
        if (player != null) {
            if (player.getHeldItemMainhand() == stack) hand = net.minecraft.util.EnumHand.MAIN_HAND;
            else if (player.getHeldItemOffhand() == stack) hand = net.minecraft.util.EnumHand.OFF_HAND;
        }
        return net.minecraftforge.event.ForgeEventFactory.onApplyBonemeal(player, world, pos, state, stack, hand);
    }

    /** Forge 1.16's {@code stack.areCapsCompatible(provider)}: 1.12's, when the other is a stack (else nothing to differ). */
    public static boolean areCapsCompatible(net.minecraft.item.ItemStack stack, Object other) {
        return !(other instanceof net.minecraft.item.ItemStack) || stack.areCapsCompatible((net.minecraft.item.ItemStack) other);
    }
}

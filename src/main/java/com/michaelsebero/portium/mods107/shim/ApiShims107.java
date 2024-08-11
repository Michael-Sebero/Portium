package com.michaelsebero.portium.mods107.shim;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 1.7.10 Forge/FML and game calls 1.12 has differently, first needed by Ars Magica 2 and Witchery. */
public final class ApiShims107 {

    // ---- Registering ----

    /** {@code GameRegistry.registerItem(item, name)} (the form returning nothing). */
    public static void registerItem(Item item, String name) {
        GameShims107.registerItem(item, name);
    }

    private static int armourPrefixes = 5;

    /** {@code RenderingRegistry.addNewArmourRendererPrefix(name)}: 1.12 has no armour prefixes; a new index each time. */
    public static int addArmourRendererPrefix(String prefix) {
        return armourPrefixes++;
    }

    /** {@code RenderingRegistry.registerBlockHandler(id, handler)}: the handler names its own id. */
    public static void registerBlockHandler(int id, com.michaelsebero.portium.mods107.api.ISimpleBlockRenderingHandler handler) {
        ClientShims107.registerBlockHandler(handler);
    }

    @Nullable
    public static Block findBlock(String modid, String name) {
        ResourceLocation id = new ResourceLocation(modid.toLowerCase(java.util.Locale.ROOT), name);
        return ForgeRegistries.BLOCKS.containsKey(id) ? ForgeRegistries.BLOCKS.getValue(id) : null;
    }

    @Nullable
    public static Item findItem(String modid, String name) {
        ResourceLocation id = new ResourceLocation(modid.toLowerCase(java.util.Locale.ROOT), name);
        return ForgeRegistries.ITEMS.containsKey(id) ? ForgeRegistries.ITEMS.getValue(id) : null;
    }

    @Nullable
    public static ItemStack findItemStack(String modid, String name, int count) {
        Item item = findItem(modid, name);
        if (item == null) {
            Block block = findBlock(modid, name);
            if (block != null) item = Item.getItemFromBlock(block);
        }
        return item == null ? null : new ItemStack(item, count);
    }

    /** {@code new Item()} in 1.7.10 code: Portium's 1.7.10 item, so setTextureName and the like work on it. */
    public static Item plainItem() {
        return new com.michaelsebero.portium.mods107.adapter.Item107();
    }

    /** 1.7.10's {@code item.setTextureName(name)} (not 1.12's static item lookup by name, which has its id). */
    public static Item setTextureName(Item item, String name) {
        // Any 1.7.10 item: also those under deeper game items (armour, tools, food: TraitCopy107), not only Item107's.
        if (item instanceof com.michaelsebero.portium.mods107.adapter.LegacyItem107) return ((com.michaelsebero.portium.mods107.adapter.LegacyItem107) item).func_111206_d(name);
        return item;
    }

    /** {@code EnchantmentHelper.getEnchantments(stack)}, keyed by 1.7.10's enchantment numbers. */
    public static Map<Integer, Integer> enchantments(ItemStack stack) {
        Map<Integer, Integer> byId = new java.util.LinkedHashMap<>();
        if (stack == null) return byId;
        for (Map.Entry<net.minecraft.enchantment.Enchantment, Integer> entry : net.minecraft.enchantment.EnchantmentHelper.getEnchantments(stack).entrySet()) {
            byId.put(ItemShims107.enchantmentId(entry.getKey()), entry.getValue());
        }
        return byId;
    }

    /** {@code EnchantmentHelper.setEnchantments(map, stack)} with 1.7.10's numbers (or 1.12's enchantments) as keys. */
    public static void setEnchantments(Map<?, ?> enchantments, ItemStack stack) {
        if (stack == null) return;
        Map<net.minecraft.enchantment.Enchantment, Integer> byEnchantment = new java.util.LinkedHashMap<>();
        net.minecraft.enchantment.Enchantment[] list = GameShims107.enchantmentList();
        for (Map.Entry<?, ?> entry : enchantments.entrySet()) {
            Object key = entry.getKey();
            net.minecraft.enchantment.Enchantment enchantment = key instanceof net.minecraft.enchantment.Enchantment ? (net.minecraft.enchantment.Enchantment) key
                    : key instanceof Integer && (Integer) key >= 0 && (Integer) key < list.length ? list[(Integer) key] : null;
            if (enchantment == null && key instanceof Integer) enchantment = net.minecraft.enchantment.Enchantment.getEnchantmentByID((Integer) key);
            if (enchantment != null && entry.getValue() instanceof Integer) byEnchantment.put(enchantment, (Integer) entry.getValue());
        }
        net.minecraft.enchantment.EnchantmentHelper.setEnchantments(byEnchantment, stack);
    }

    /** 1.7.10's {@code new ItemSlab(block, half, double, isDouble)}: 1.12's knows which is which from the two slabs. */
    public static net.minecraft.item.ItemSlab itemSlab(Block block, net.minecraft.block.BlockSlab half, net.minecraft.block.BlockSlab whole, boolean isDouble) {
        return new net.minecraft.item.ItemSlab(block, half, whole);
    }

    private static final List<Object[]> PENDING_SPAWNS = new ArrayList<>();

    /**
     * {@code EntityRegistry.addSpawn(class, weight, min, max, type, biomes...)}: 1.12's spawner makes the entity from its
     * registration, and crashes the world's tick on a class that has none (a mod whose set-up failed part way); such a
     * spawn waits until the class is registered (checked after the mods' post-init), and is left out if it never is.
     */
    @SuppressWarnings("unchecked")
    public static void addSpawn(Class<?> type, int weight, int min, int max, net.minecraft.entity.EnumCreatureType creature, net.minecraft.world.biome.Biome[] biomes) {
        if (!net.minecraft.entity.EntityLiving.class.isAssignableFrom(type)) return;
        if (net.minecraftforge.fml.common.registry.EntityRegistry.getEntry((Class<? extends Entity>) type) != null) {
            net.minecraftforge.fml.common.registry.EntityRegistry.addSpawn((Class<? extends net.minecraft.entity.EntityLiving>) type, weight, min, max, creature, biomes);
        } else {
            synchronized (PENDING_SPAWNS) {
                PENDING_SPAWNS.add(new Object[]{type, weight, min, max, creature, biomes});
            }
        }
    }

    /** After the mods' post-init: the spawns kept for classes registered since; the rest left out. */
    @SuppressWarnings("unchecked")
    public static void flushSpawns() {
        List<Object[]> pending;
        synchronized (PENDING_SPAWNS) {
            pending = new ArrayList<>(PENDING_SPAWNS);
            PENDING_SPAWNS.clear();
        }
        for (Object[] spawn : pending) {
            Class<? extends net.minecraft.entity.EntityLiving> type = (Class<? extends net.minecraft.entity.EntityLiving>) spawn[0];
            if (net.minecraftforge.fml.common.registry.EntityRegistry.getEntry(type) != null) {
                net.minecraftforge.fml.common.registry.EntityRegistry.addSpawn(type, (Integer) spawn[1], (Integer) spawn[2], (Integer) spawn[3],
                        (net.minecraft.entity.EnumCreatureType) spawn[4], (net.minecraft.world.biome.Biome[]) spawn[5]);
            } else {
                org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("Left out the natural spawns of {}: it was never registered", type.getName());
            }
        }
    }

    public static int fullLight(net.minecraft.world.World world, int x, int y, int z) {
        return y < 0 ? 0 : world.getLight(new net.minecraft.util.math.BlockPos(x, y, z));
    }

    public static int interactX(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        return event.getPos().getX();
    }

    public static int interactY(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        return event.getPos().getY();
    }

    public static int interactZ(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        return event.getPos().getZ();
    }

    /** The clicked face as 1.7.10 numbered it (-1 for none). */
    public static int interactFace(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        return event.getFace() == null ? -1 : event.getFace().getIndex();
    }

    public static net.minecraft.world.World interactWorld(net.minecraftforge.event.entity.player.PlayerInteractEvent event) {
        return event.getWorld();
    }

    /** 1.7.10's nearest-target AI with an entity selector: 1.12's takes it as a predicate, which the selector is. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static net.minecraft.entity.ai.EntityAINearestAttackableTarget nearestTarget(net.minecraft.entity.EntityCreature creature, Class type, int chance,
                                                                                         boolean needsSight, boolean nearby,
                                                                                         com.michaelsebero.portium.mods107.api.IEntitySelector107 selector) {
        return new net.minecraft.entity.ai.EntityAINearestAttackableTarget(creature, type, chance, needsSight, nearby, selector);
    }

    /** 1.7.10's {@code block.setBlockTextureName(name)} through the plain block type: a 1.7.10 block's own. */
    public static Block setBlockTextureName(Block block, String name) {
        if (block instanceof com.michaelsebero.portium.mods107.adapter.LegacyBlock107) return ((com.michaelsebero.portium.mods107.adapter.LegacyBlock107) block).func_149658_d(name);
        return block;
    }

    /** 1.7.10's {@code ItemDye.dyeColorNames}, by damage (0 black .. 15 white). */
    public static String[] dyeColourNames() {
        return new String[]{"black", "red", "green", "brown", "blue", "purple", "cyan", "silver", "gray", "pink", "lime", "yellow", "lightBlue", "magenta", "orange", "white"};
    }

    /** 1.7.10's {@code ItemDye.field_150921_b}: the dyes' icon names. */
    public static String[] dyeIconNames() {
        return new String[]{"black", "red", "green", "brown", "blue", "purple", "cyan", "silver", "gray", "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"};
    }

    /**
     * {@code GameRegistry.registerTileEntity(class, name)}: 1.7.10's maps let one class have several names; 1.12's
     * registry has one name a class, so a class already registered keeps its first.
     */
    @SuppressWarnings({"unchecked", "deprecation"})
    public static void registerTileEntity(Class<?> type, String name) {
        if (net.minecraft.tileentity.TileEntity.getKey((Class<? extends net.minecraft.tileentity.TileEntity>) type) != null) {
            org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").debug("{} is registered already; not again as {}", type.getName(), name);
            return;
        }
        net.minecraftforge.fml.common.registry.GameRegistry.registerTileEntity((Class<? extends net.minecraft.tileentity.TileEntity>) type, name);
    }

    /** {@code material.getDurability(armorType)}, by 1.7.10's slot number (0 helmet .. 3 boots). */
    public static int armorDurability(net.minecraft.item.ItemArmor.ArmorMaterial material, int armorType) {
        return material.getDurability(ItemShims107.armorSlot(armorType));
    }

    /** {@code material.getDamageReductionAmount(armorType)}. */
    public static int armorReduction(net.minecraft.item.ItemArmor.ArmorMaterial material, int armorType) {
        return material.getDamageReductionAmount(ItemShims107.armorSlot(armorType));
    }

    /** {@code EntityList.getStringFromID(id)}: the entity's 1.7.10-style name (1.12's translation name), or null. */
    @Nullable
    public static String entityNameById(int id) {
        Class<? extends Entity> type = entityClassById(id);
        if (type == null) return null;
        net.minecraftforge.fml.common.registry.EntityEntry entry = net.minecraftforge.fml.common.registry.EntityRegistry.getEntry(type);
        return entry == null ? null : entry.getName();
    }

    /** {@code registry.getNameForObject(object)}: 1.7.10's registries named by strings, 1.12's by resource locations. */
    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static String registryName(net.minecraft.util.registry.RegistryNamespaced registry, Object object) {
        Object name = registry.getNameForObject(object);
        return name == null ? null : name.toString();
    }

    // ---- Second round: blocks ----

    private static double bound(Block block, int which) {
        if (block instanceof com.michaelsebero.portium.mods107.adapter.LegacyBlock107) return ((com.michaelsebero.portium.mods107.adapter.LegacyBlock107) block).portium$bound(which);
        return which < 3 ? 0.0D : 1.0D;
    }

    public static double blockBound0(Block block) { return bound(block, 0); }
    public static double blockBound1(Block block) { return bound(block, 1); }
    public static double blockBound2(Block block) { return bound(block, 2); }
    public static double blockBound3(Block block) { return bound(block, 3); }
    public static double blockBound4(Block block) { return bound(block, 4); }
    public static double blockBound5(Block block) { return bound(block, 5); }

    public static void blockItemRenderBounds(Block block) {
        if (block instanceof com.michaelsebero.portium.mods107.adapter.LegacyBlock107) ((com.michaelsebero.portium.mods107.adapter.LegacyBlock107) block).func_149683_g();
    }

    @SuppressWarnings("deprecation")
    public static float blockExplosionResistance(Block block, Entity entity, net.minecraft.world.World world, int x, int y, int z, double ex, double ey, double ez) {
        return block.getExplosionResistance(entity);
    }

    @SuppressWarnings("deprecation")
    public static boolean blockHasTile(Block block, int meta) {
        return block.hasTileEntity(block.getStateFromMeta(meta));
    }

    public static boolean blockIsWood(Block block, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return block.isWood(world, new net.minecraft.util.math.BlockPos(x, y, z));
    }

    public static boolean blockRemovedByPlayer(Block block, net.minecraft.world.World world, EntityPlayer player, int x, int y, int z, boolean harvest) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        return block.removedByPlayer(world.getBlockState(pos), world, pos, player, harvest);
    }

    public static boolean blockRemovedByPlayer(Block block, net.minecraft.world.World world, EntityPlayer player, int x, int y, int z) {
        return blockRemovedByPlayer(block, world, player, x, y, z, false);
    }

    /** 1.7.10's {@code BlockDoor.getFullMetadata}: the lower half's facing and open bits, top bit, the upper half's hinge as 16. */
    public static int doorFullMeta(net.minecraft.block.BlockDoor door, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        int meta = meta(world, pos);
        boolean upper = (meta & 8) != 0;
        int lower = upper ? meta(world, pos.down()) : meta;
        int top = upper ? meta : meta(world, pos.up());
        return lower & 7 | (upper ? 8 : 0) | ((top & 1) != 0 ? 16 : 0);
    }

    private static int meta(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
        net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
        return state.getBlock().getMetaFromState(state);
    }

    public static String blockTextureName(Block block) {
        return block instanceof com.michaelsebero.portium.mods107.adapter.LegacyBlock107 ? ((com.michaelsebero.portium.mods107.adapter.LegacyBlock107) block).portium$textureName() : null;
    }

    public static void setBlockTextureNameField(Block block, String name) {
        if (block instanceof com.michaelsebero.portium.mods107.adapter.LegacyBlock107) ((com.michaelsebero.portium.mods107.adapter.LegacyBlock107) block).portium$setTextureName(name);
    }

    public static boolean growMushroom(net.minecraft.block.BlockMushroom mushroom, net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        return mushroom.generateBigMushroom(world, pos, world.getBlockState(pos), random);
    }

    /** 1.7.10's {@code primeTnt(world, x, y, z, meta, igniter)}: lit when the meta's low bit is set. */
    public static void primeTnt(net.minecraft.block.BlockTNT tnt, net.minecraft.world.World world, int x, int y, int z, int meta, net.minecraft.entity.EntityLivingBase igniter) {
        tnt.explode(world, new net.minecraft.util.math.BlockPos(x, y, z), tnt.getDefaultState().withProperty(net.minecraft.block.BlockTNT.EXPLODE, (meta & 1) == 1), igniter);
    }

    /** A tree generator's {@code isReplaceable(world, x, y, z)}: air, leaves, wood, or what trees grow into. */
    public static boolean treeReplaceable(Object generator, net.minecraft.world.World world, int x, int y, int z) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        net.minecraft.block.state.IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        net.minecraft.block.material.Material material = state.getMaterial();
        return block.isAir(state, world, pos) || block.isLeaves(state, world, pos) || block.isWood(world, pos)
                || material == net.minecraft.block.material.Material.AIR || material == net.minecraft.block.material.Material.LEAVES
                || block == net.minecraft.init.Blocks.GRASS || block == net.minecraft.init.Blocks.DIRT || block == net.minecraft.init.Blocks.LOG
                || block == net.minecraft.init.Blocks.LOG2 || block == net.minecraft.init.Blocks.SAPLING || block == net.minecraft.init.Blocks.VINE;
    }

    // ---- Second round: items ----

    public static com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier> itemAttributes(Item item) {
        return item.getItemAttributeModifiers(net.minecraft.inventory.EntityEquipmentSlot.MAINHAND);
    }

    public static com.michaelsebero.portium.mods107.api.IIcon itemPassIcon(Item item, int damage, int pass) {
        return item instanceof com.michaelsebero.portium.mods107.adapter.Item107 ? ((com.michaelsebero.portium.mods107.adapter.Item107) item).func_77618_c(damage, pass) : null;
    }

    public static com.michaelsebero.portium.mods107.api.IIcon itemUseIcon(Item item, ItemStack stack, int pass, EntityPlayer player, ItemStack using, int remaining) {
        return item instanceof com.michaelsebero.portium.mods107.adapter.Item107
                ? ((com.michaelsebero.portium.mods107.adapter.Item107) item).getIcon(stack, pass, player, using, remaining) : null;
    }

    /** 1.7.10's {@code item.onItemRightClick(stack, world, player)} on any item: a 1.7.10 item's own, else 1.12's (main hand). */
    public static ItemStack itemRightClick(Item item, ItemStack stack, net.minecraft.world.World world, EntityPlayer player) {
        if (item instanceof com.michaelsebero.portium.mods107.adapter.LegacyItem107) return ((com.michaelsebero.portium.mods107.adapter.LegacyItem107) item).func_77659_a(stack, world, player);
        ItemStack result = item.onItemRightClick(world, player, net.minecraft.util.EnumHand.MAIN_HAND).getResult();
        return result.isEmpty() ? null : result;
    }

    /** 1.7.10's {@code stack.setItem(item)}: 1.12 keeps the item in a final field. */
    public static void stackSetItem(ItemStack stack, Item item) {
        try {
            java.lang.reflect.Field field = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(ItemStack.class, "field_151002_e", "item");
            FinalFields107.set(field, stack, item);
        } catch (RuntimeException | IllegalAccessException e) {
            org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").debug("Couldn't change the item of {}", stack, e);
        }
    }

    /** 1.7.10's {@code recipe.getRecipeSize()}: how many ingredients. */
    public static int recipeSize(net.minecraft.item.crafting.IRecipe recipe) {
        return recipe.getIngredients().size();
    }

    /** 1.7.10's {@code getMaxEnchantmentLevel(id, stacks)}: the highest level of the enchantment on any of them. */
    public static int maxEnchantmentLevel(int id, ItemStack[] stacks) {
        net.minecraft.enchantment.Enchantment[] list = GameShims107.enchantmentList();
        net.minecraft.enchantment.Enchantment enchantment = id >= 0 && id < list.length && list[id] != null ? list[id] : net.minecraft.enchantment.Enchantment.getEnchantmentByID(id);
        if (enchantment == null || stacks == null) return 0;
        int best = 0;
        for (ItemStack stack : stacks) if (stack != null) best = Math.max(best, net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(enchantment, stack));
        return best;
    }

    // ---- Second round: entities ----

    /** Setting an egg's spawned entity by number: 1.12's egg names it; set by the number's registered name. */
    public static void setEggSpawnedId(EntityList.EntityEggInfo info, int id) {}

    public static void setEndermanCarried(net.minecraft.entity.monster.EntityEnderman enderman, int id) {
        Block block = Block.getBlockById(id);
        enderman.setHeldBlockState(block == net.minecraft.init.Blocks.AIR ? null : block.getDefaultState());
    }

    public static int endermanCarried(net.minecraft.entity.monster.EntityEnderman enderman) {
        net.minecraft.block.state.IBlockState state = enderman.getHeldBlockState();
        return state == null ? 0 : Block.getIdFromBlock(state.getBlock());
    }

    /** 1.7.10's skeleton type (1 wither): 1.12 makes wither skeletons a class of their own, so it can't change. */
    public static void setSkeletonType(Object skeleton, int type) {}

    public static int skeletonType(Object skeleton) {
        return skeleton instanceof net.minecraft.entity.monster.EntityWitherSkeleton ? 1 : 0;
    }

    /** 1.7.10's {@code tameable.setOwner(name or uuid)}. */
    public static void setTameableOwner(net.minecraft.entity.passive.EntityTameable tameable, String owner) {
        if (owner == null || owner.isEmpty()) {
            tameable.setOwnerId(null);
            return;
        }
        try {
            tameable.setOwnerId(java.util.UUID.fromString(owner));
        } catch (IllegalArgumentException notUuid) {
            EntityPlayer player = tameable.world.getPlayerEntityByName(owner);
            if (player != null) tameable.setOwnerId(player.getUniqueID());
        }
    }

    public static boolean isOnTeam(net.minecraft.entity.EntityLivingBase entity, net.minecraft.scoreboard.Team team) {
        return entity.getTeam() != null && entity.getTeam().isSameTeam(team);
    }

    public static boolean isPotionActive(net.minecraft.entity.EntityLivingBase entity, int id) {
        net.minecraft.potion.Potion potion = PotionShims107.byId(id);
        return potion != null && entity.isPotionActive(potion);
    }

    public static void chatMessage(EntityPlayer player, net.minecraft.util.text.ITextComponent message) {
        player.sendStatusMessage(message, false);
    }

    /** 1.7.10's {@code getAvoidsWater()}: 1.12's navigators don't keep it; no. */
    public static boolean avoidsWater(net.minecraft.pathfinding.PathNavigate navigator) {
        return false;
    }

    /** 1.7.10's {@code entity.writeToNBT(tag)} (returning nothing). */
    public static void entityWriteToNBT(Entity entity, net.minecraft.nbt.NBTTagCompound tag) {
        entity.writeToNBT(tag);
    }

    // ---- Second round: block entities, world ----

    public static void setTileX(net.minecraft.tileentity.TileEntity te, int x) {
        te.setPos(new net.minecraft.util.math.BlockPos(x, te.getPos().getY(), te.getPos().getZ()));
    }

    public static void setTileY(net.minecraft.tileentity.TileEntity te, int y) {
        te.setPos(new net.minecraft.util.math.BlockPos(te.getPos().getX(), y, te.getPos().getZ()));
    }

    public static void setTileZ(net.minecraft.tileentity.TileEntity te, int z) {
        te.setPos(new net.minecraft.util.math.BlockPos(te.getPos().getX(), te.getPos().getY(), z));
    }

    public static boolean canSnowAt(net.minecraft.world.World world, int x, int y, int z, boolean checkLight) {
        return world.canSnowAt(new net.minecraft.util.math.BlockPos(x, y, z), checkLight);
    }

    public static com.michaelsebero.portium.mods107.api.ChunkCoordinates spawnPoint(net.minecraft.world.World world) {
        net.minecraft.util.math.BlockPos pos = world.getSpawnPoint();
        return new com.michaelsebero.portium.mods107.api.ChunkCoordinates(pos.getX(), pos.getY(), pos.getZ());
    }

    /** 1.7.10's {@code getBlockPowerInput(x, y, z)}: the strongest direct power into the block. */
    public static int blockPowerInput(net.minecraft.world.World world, int x, int y, int z) {
        return world.getStrongPower(new net.minecraft.util.math.BlockPos(x, y, z));
    }

    public static void markAndNotifyBlock(net.minecraft.world.World world, int x, int y, int z, net.minecraft.world.chunk.Chunk chunk, Block old, Block now, int flags) {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(x, y, z);
        world.markAndNotifyBlock(pos, chunk, old.getDefaultState(), world.getBlockState(pos), flags);
    }

    /** 1.7.10's {@code box.contract(x, y, z)}: each side moved in by the amounts. */
    public static net.minecraft.util.math.AxisAlignedBB contract(net.minecraft.util.math.AxisAlignedBB box, double x, double y, double z) {
        return new net.minecraft.util.math.AxisAlignedBB(box.minX + x, box.minY + y, box.minZ + z, box.maxX - x, box.maxY - y, box.maxZ - z);
    }

    /** 1.7.10's {@code formatting.getFormattingCode()}: the character after the section sign. */
    public static char formattingCode(net.minecraft.util.text.TextFormatting formatting) {
        String text = formatting.toString();
        return text.length() > 1 ? text.charAt(1) : 'r';
    }

    public static net.minecraft.entity.player.EntityPlayerMP[] matchPlayers(net.minecraft.command.ICommandSender sender, String token) {
        try {
            return net.minecraft.command.EntitySelector.matchEntities(sender, token, net.minecraft.entity.player.EntityPlayerMP.class)
                    .toArray(new net.minecraft.entity.player.EntityPlayerMP[0]);
        } catch (net.minecraft.command.CommandException e) {
            return new net.minecraft.entity.player.EntityPlayerMP[0];
        }
    }

    public static Block plantBlock(net.minecraftforge.common.IPlantable plantable, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        net.minecraft.block.state.IBlockState state = plantable.getPlant(world, new net.minecraft.util.math.BlockPos(x, y, z));
        return state == null ? null : state.getBlock();
    }

    public static int snapshotX(net.minecraftforge.common.util.BlockSnapshot snapshot) { return snapshot.getPos().getX(); }
    public static int snapshotY(net.minecraftforge.common.util.BlockSnapshot snapshot) { return snapshot.getPos().getY(); }
    public static int snapshotZ(net.minecraftforge.common.util.BlockSnapshot snapshot) { return snapshot.getPos().getZ(); }

    public static boolean harvestCheck(EntityPlayer player, Block block, boolean success) {
        return net.minecraftforge.event.ForgeEventFactory.doPlayerHarvestCheck(player, block.getDefaultState(), success);
    }

    public static net.minecraftforge.event.world.BlockEvent.PlaceEvent blockPlace(EntityPlayer player, net.minecraftforge.common.util.BlockSnapshot snapshot,
                                                                                  com.michaelsebero.portium.mods107.api.ForgeDirection side) {
        return net.minecraftforge.event.ForgeEventFactory.onPlayerBlockPlace(player, snapshot, side == null ? net.minecraft.util.EnumFacing.UP : side.facing(),
                net.minecraft.util.EnumHand.MAIN_HAND);
    }

    @SuppressWarnings("unchecked")
    public static net.minecraftforge.event.world.BlockEvent.MultiPlaceEvent multiBlockPlace(EntityPlayer player, List<?> snapshots,
                                                                                            com.michaelsebero.portium.mods107.api.ForgeDirection side) {
        return net.minecraftforge.event.ForgeEventFactory.onPlayerMultiBlockPlace(player, (List<net.minecraftforge.common.util.BlockSnapshot>) snapshots,
                side == null ? net.minecraft.util.EnumFacing.UP : side.facing(), net.minecraft.util.EnumHand.MAIN_HAND);
    }

    /** 1.7.10's {@code TerrainGen.populate(provider, ...)}: 1.12's takes the world's generator. */
    public static boolean populate(Object provider, net.minecraft.world.World world, java.util.Random random, int chunkX, int chunkZ, boolean village,
                                   net.minecraftforge.event.terraingen.PopulateChunkEvent.Populate.EventType type) {
        net.minecraft.world.gen.IChunkGenerator generator = provider instanceof net.minecraft.world.gen.IChunkGenerator ? (net.minecraft.world.gen.IChunkGenerator) provider
                : world instanceof net.minecraft.world.WorldServer ? ((net.minecraft.world.WorldServer) world).getChunkProvider().chunkGenerator : null;
        return generator == null || net.minecraftforge.event.terraingen.TerrainGen.populate(generator, world, random, chunkX, chunkZ, village, type);
    }

    // ---- Recipes ----

    public static net.minecraftforge.oredict.ShapedOreRecipe shapedOre(Block result, Object[] recipe) {
        return GameShims107.shapedOre(new ItemStack(result), recipe);
    }

    public static net.minecraftforge.oredict.ShapedOreRecipe shapedOre(Item result, Object[] recipe) {
        return GameShims107.shapedOre(new ItemStack(result), recipe);
    }

    /** {@code new ShapelessRecipes(result, stacks)}: 1.12's takes ingredients. */
    public static net.minecraft.item.crafting.ShapelessRecipes shapeless(ItemStack result, List<?> stacks) {
        net.minecraft.util.NonNullList<net.minecraft.item.crafting.Ingredient> ingredients = net.minecraft.util.NonNullList.create();
        for (Object each : stacks) {
            if (each instanceof ItemStack) ingredients.add(net.minecraft.item.crafting.Ingredient.fromStacks((ItemStack) each));
        }
        return new net.minecraft.item.crafting.ShapelessRecipes("", result == null ? ItemStack.EMPTY : result, ingredients);
    }

    // ---- Entities ----

    /** {@code player.getCurrentArmor(slot)}: the armour in a slot (0 boots .. 3 helmet), null for none (1.7.10's empty). */
    @Nullable
    public static ItemStack currentArmor(EntityPlayer player, int slot) {
        // Not 1.12's armorItemInSlot, which is client-only (a dedicated server has no such method).
        return armorInSlot(player.inventory, slot);
    }

    /** {@code entity.moveEntity(x, y, z)}: 1.12's move, as the entity itself moves. */
    public static void moveEntity(Entity entity, double x, double y, double z) {
        entity.move(net.minecraft.entity.MoverType.SELF, x, y, z);
    }

    public static net.minecraft.entity.effect.EntityLightningBolt lightning(net.minecraft.world.World world, double x, double y, double z) {
        return new net.minecraft.entity.effect.EntityLightningBolt(world, x, y, z, false);
    }

    /** {@code LivingAttackEvent.ammount}. */
    public static float attackAmount(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        return event.getAmount();
    }

    /** {@code EntityList.classToStringMapping}: each registered entity class's name. */
    public static Map<Class<?>, String> classToName() {
        Map<Class<?>, String> names = new HashMap<>();
        for (net.minecraftforge.fml.common.registry.EntityEntry entry : ForgeRegistries.ENTITIES.getValuesCollection()) {
            names.put(entry.getEntityClass(), entry.getName());
        }
        return names;
    }

    /** {@code eggInfo.spawnedID}: the spawned entity's number. */
    public static int eggSpawnedId(EntityList.EntityEggInfo info) {
        net.minecraftforge.fml.common.registry.EntityEntry entry = ForgeRegistries.ENTITIES.getValue(info.spawnedID);
        return entry == null ? -1 : EntityList.getID(entry.getEntityClass());
    }

    // ---- Biomes ----

    /** 1.7.10's biome types were an enum (mods switch on them); 1.12's are a class: their order, fixed as made. */
    public static BiomeDictionary.Type[] biomeTypes() {
        return BiomeDictionary.Type.getAll().toArray(new BiomeDictionary.Type[0]);
    }

    public static int biomeTypeOrdinal(BiomeDictionary.Type type) {
        int index = 0;
        for (BiomeDictionary.Type each : BiomeDictionary.Type.getAll()) {
            if (each == type) return index;
            index++;
        }
        return -1;
    }

    /** {@code BiomeDictionary.registerAllBiomes()}: 1.12 tags its biomes itself. */
    public static void registerAllBiomes() {}

    /** {@code BiomeManager.warmBiomes}: what's added goes to 1.12's warm biomes. */
    public static List<BiomeManager.BiomeEntry> warmBiomes() {
        List<BiomeManager.BiomeEntry> current = BiomeManager.getBiomes(BiomeManager.BiomeType.WARM);
        return new ArrayList<BiomeManager.BiomeEntry>(current == null ? java.util.Collections.emptyList() : current) {
            @Override
            public boolean add(BiomeManager.BiomeEntry entry) {
                BiomeManager.addBiome(BiomeManager.BiomeType.WARM, entry);
                return super.add(entry);
            }
        };
    }

    // ---- Client and network ----

    public static net.minecraftforge.fml.common.network.internal.FMLProxyPacket proxyPacket(io.netty.buffer.ByteBuf buffer, String channel) {
        return new net.minecraftforge.fml.common.network.internal.FMLProxyPacket(new net.minecraft.network.PacketBuffer(buffer), channel);
    }


    // ---- Witchery, third round ----

    private static final java.util.concurrent.ConcurrentHashMap<String, java.util.Optional<java.lang.reflect.Method>> LEGACY = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * A 1.7.10 method a mod's class declares (Forge's names didn't change, so its override is still there, translated), or
     * null: the shims call it first, so an override keeps working, and otherwise do what the game's own method did.
     */
    @Nullable
    static java.lang.reflect.Method legacy(@Nullable Object target, String name, Class<?>... params) {
        if (target == null) return null;
        Class<?> type = target.getClass();
        StringBuilder key = new StringBuilder(type.getName()).append('.').append(name);
        for (Class<?> param : params) key.append(',').append(param.getName());
        return LEGACY.computeIfAbsent(key.toString(), k -> {
            try {
                java.lang.reflect.Method method = type.getMethod(name, params);
                String owner = method.getDeclaringClass().getName();
                if (owner.startsWith("net.minecraft") || owner.startsWith("com.michaelsebero.portium.")) return java.util.Optional.empty();
                method.setAccessible(true);
                return java.util.Optional.of(method);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                // LinkageError: the class has a member typed by a class this side lacks (a server and a client particle type).
                return java.util.Optional.empty();
            }
        }).orElse(null);
    }

    @Nullable
    public static net.minecraft.entity.EntityLivingBase attackTarget(net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent event) {
        return event.getTarget();
    }

    private static java.lang.reflect.Field sitTask;

    /** {@code tameable.aiSit}, made the first time it's asked for if the entity hasn't one (see Redirects107). */
    public static net.minecraft.entity.ai.EntityAISit sitTask(net.minecraft.entity.passive.EntityTameable tameable) {
        try {
            if (sitTask == null) {
                java.lang.reflect.Field field = net.minecraft.entity.passive.EntityTameable.class.getDeclaredField(
                        WorldShims107.srgOrIn(net.minecraft.entity.passive.EntityTameable.class, "field_70911_d", "aiSit"));
                field.setAccessible(true);
                sitTask = field;
            }
            net.minecraft.entity.ai.EntityAISit sit = (net.minecraft.entity.ai.EntityAISit) sitTask.get(tameable);
            if (sit == null) {
                sit = new net.minecraft.entity.ai.EntityAISit(tameable);
                sitTask.set(tameable, sit);
            }
            return sit;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("EntityTameable.aiSit", e);
        }
    }

    /** 1.12's {@code EntityList.getClassFromID}, which is client-only: the entity registry's entry by number. */
    @Nullable
    @SuppressWarnings("unchecked")
    public static Class<? extends Entity> entityClassById(int id) {
        net.minecraftforge.fml.common.registry.EntityEntry entry = net.minecraftforge.registries.GameData.getEntityRegistry().getValue(id);
        return entry == null ? null : entry.getEntityClass();
    }

    /** 1.7.10's {@code inventory.armorItemInSlot(slot)} (client-only in 1.12): armour by slot, boots first, null when empty. */
    @Nullable
    public static ItemStack armorInSlot(net.minecraft.entity.player.InventoryPlayer inventory, int slot) {
        if (slot < 0 || slot >= inventory.armorInventory.size()) return null;
        return legacyStack(inventory.armorInventory.get(slot));
    }

    static Object invoke(java.lang.reflect.Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new RuntimeException(cause);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    /** Set while Item107 asks an item's two-argument {@code hasEffect}. */
    public static final ThreadLocal<Boolean> GLINT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** A 1.7.10 facing number (south, west, north, east), as 1.12's facing. */
    public static net.minecraft.util.EnumFacing facing(int number) {
        return net.minecraft.util.EnumFacing.byHorizontalIndex(number & 3);
    }

    private static net.minecraft.util.math.BlockPos at(int x, int y, int z) {
        return new net.minecraft.util.math.BlockPos(x, y, z);
    }

    @Nullable
    private static ItemStack legacyStack(ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : stack;
    }

    private static ItemStack gameStack(@Nullable ItemStack stack) {
        return stack == null ? ItemStack.EMPTY : stack;
    }

    /** Forge 1.7.10's {@code BlockFire.setFireInfo(block, encouragement, flammability)}. */
    public static void setFireInfo(net.minecraft.block.BlockFire fire, Block block, int encouragement, int flammability) {
        fire.setFireInfo(block, encouragement, flammability);
    }

    /** Forge 1.7.10's {@code player.getDisplayName()}: the name as shown (after the name-format event), a string. */
    public static String displayNameString(EntityPlayer player) {
        return player.getDisplayNameString();
    }

    // Beds.

    public static int bedDirection(Block block, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        java.lang.reflect.Method own = legacy(block, "getBedDirection", net.minecraft.world.IBlockAccess.class, int.class, int.class, int.class);
        if (own != null) return (Integer) invoke(own, block, world, x, y, z);
        net.minecraft.util.math.BlockPos pos = at(x, y, z);
        return block.getBedDirection(world.getBlockState(pos), world, pos).getHorizontalIndex();
    }

    @Nullable
    public static com.michaelsebero.portium.mods107.api.ChunkCoordinates bedSpawnPosition(Block block, net.minecraft.world.IBlockAccess world, int x, int y, int z, EntityPlayer player) {
        java.lang.reflect.Method own = legacy(block, "getBedSpawnPosition", net.minecraft.world.IBlockAccess.class, int.class, int.class, int.class, EntityPlayer.class);
        if (own != null) return (com.michaelsebero.portium.mods107.api.ChunkCoordinates) invoke(own, block, world, x, y, z, player);
        net.minecraft.util.math.BlockPos pos = at(x, y, z);
        net.minecraft.util.math.BlockPos spawn = block.getBedSpawnPosition(world.getBlockState(pos), world, pos, player);
        return spawn == null ? null : new com.michaelsebero.portium.mods107.api.ChunkCoordinates(spawn.getX(), spawn.getY(), spawn.getZ());
    }

    public static boolean isBed(Block block, net.minecraft.world.IBlockAccess world, int x, int y, int z, net.minecraft.entity.EntityLivingBase sleeper) {
        java.lang.reflect.Method own = legacy(block, "isBed", net.minecraft.world.IBlockAccess.class, int.class, int.class, int.class, net.minecraft.entity.EntityLivingBase.class);
        if (own != null) return (Boolean) invoke(own, block, world, x, y, z, sleeper);
        net.minecraft.util.math.BlockPos pos = at(x, y, z);
        return block.isBed(world.getBlockState(pos), world, pos, sleeper);
    }

    @SuppressWarnings("deprecation")
    public static int quantityDropped(Block block, int meta, int fortune, java.util.Random random) {
        java.lang.reflect.Method own = legacy(block, "quantityDropped", int.class, int.class, java.util.Random.class);
        if (own != null) return (Integer) invoke(own, block, meta, fortune, random);
        return block.quantityDropped(block.getStateFromMeta(meta), fortune, random);
    }

    private static final int[][] BED_FOOT_TO_HEAD = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};

    /** 1.7.10's {@code BlockBed.field_149981_a}: the head's offset from the foot, by direction. */
    public static int[][] bedFootToHead() {
        return BED_FOOT_TO_HEAD;
    }

    public static int bedDirectionOfMeta(int meta) {
        return meta & 3;
    }

    public static boolean bedHeadOfMeta(int meta) {
        return (meta & 8) != 0;
    }

    // Other blocks.

    public static void cauldronLevel(net.minecraft.block.BlockCauldron cauldron, net.minecraft.world.World world, int x, int y, int z, int level) {
        net.minecraft.util.math.BlockPos pos = at(x, y, z);
        cauldron.setWaterLevel(world, pos, world.getBlockState(pos), Math.max(0, Math.min(3, level)));
    }

    public static int cocoaStage(int meta) {
        return (meta & 12) >> 2;
    }

    public static boolean doorOpen(net.minecraft.block.BlockDoor door, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return net.minecraft.block.BlockDoor.isOpen(world, at(x, y, z));
    }

    public static void toggleDoor(Object door, net.minecraft.world.World world, int x, int y, int z, boolean open) {
        if (door instanceof net.minecraft.block.BlockDoor) ((net.minecraft.block.BlockDoor) door).toggleDoor(world, at(x, y, z), open);
    }

    /** 1.7.10's {@code BlockFence.func_149825_a(block)}: whether a block is a fence. */
    public static boolean isFence(Block block) {
        return block instanceof net.minecraft.block.BlockFence;
    }

    /** 1.7.10's fence {@code canConnectFenceTo(world, x, y, z)}. */
    public static boolean fenceConnects(Object fence, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        net.minecraft.util.math.BlockPos pos = at(x, y, z);
        if (fence instanceof net.minecraft.block.BlockFence) return ((net.minecraft.block.BlockFence) fence).canConnectTo(world, pos, net.minecraft.util.EnumFacing.NORTH);
        Block other = world.getBlockState(pos).getBlock();
        return other == fence || other instanceof net.minecraft.block.BlockFenceGate;
    }

    /** 1.7.10's pressure plate {@code getSensitiveAABB(x, y, z)}: the box a plate senses entities in. */
    public static net.minecraft.util.math.AxisAlignedBB plateArea(Object plate, int x, int y, int z) {
        return new net.minecraft.util.math.AxisAlignedBB(x + 0.125D, y, z + 0.125D, x + 0.875D, y + 0.25D, z + 0.875D);
    }

    private static java.lang.reflect.Method plateStrength;

    /** 1.7.10's pressure plate {@code func_150065_e(world, x, y, z)}: 1.12's {@code computeRedstoneStrength}. */
    public static int plateStrength(Object plate, net.minecraft.world.World world, int x, int y, int z) {
        try {
            if (plateStrength == null) {
                for (java.lang.reflect.Method method : net.minecraft.block.BlockBasePressurePlate.class.getDeclaredMethods()) {
                    Class<?>[] params = method.getParameterTypes();
                    if (method.getReturnType() == int.class && params.length == 2 && params[0] == net.minecraft.world.World.class
                            && params[1] == net.minecraft.util.math.BlockPos.class && java.lang.reflect.Modifier.isAbstract(method.getModifiers())) {
                        method.setAccessible(true);
                        plateStrength = method;
                    }
                }
            }
            return plateStrength == null ? 0 : (Integer) plateStrength.invoke(plate, world, at(x, y, z));
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    // Enchanting.

    public static net.minecraft.enchantment.Enchantment[] bookEnchantments() {
        List<net.minecraft.enchantment.Enchantment> all = new ArrayList<>();
        for (net.minecraft.enchantment.Enchantment enchantment : net.minecraft.enchantment.Enchantment.REGISTRY) all.add(enchantment);
        return all.toArray(new net.minecraft.enchantment.Enchantment[0]);
    }

    public static int enchantmentDamageModifier(ItemStack[] stacks, net.minecraft.util.DamageSource source) {
        List<ItemStack> list = new ArrayList<>();
        if (stacks != null) for (ItemStack stack : stacks) list.add(gameStack(stack));
        return net.minecraft.enchantment.EnchantmentHelper.getEnchantmentModifierDamage(list, source);
    }

    public static List buildEnchantmentList(java.util.Random random, ItemStack stack, int level) {
        return net.minecraft.enchantment.EnchantmentHelper.buildEnchantmentList(random, gameStack(stack), level, false);
    }

    public static int lootingModifier(net.minecraft.entity.EntityLivingBase entity) {
        return net.minecraft.enchantment.EnchantmentHelper.getLootingModifier(entity);
    }

    // Entities.

    public static int zero(Object owner) {
        return 0;
    }

    public static float zeroF(Object owner) {
        return 0.0F;
    }

    /** {@code mount.riddenByEntity = rider}. */
    public static void setRiddenBy(Entity mount, @Nullable Entity rider) {
        if (rider == null) mount.removePassengers();
        else if (rider.getRidingEntity() != mount) rider.startRiding(mount, true);
    }

    /** {@code rider.ridingEntity = mount}. */
    public static void setRiding(Entity rider, @Nullable Entity mount) {
        if (mount == null) rider.dismountRidingEntity();
        else if (rider.getRidingEntity() != mount) rider.startRiding(mount, true);
    }

    public static void setInPortal(Entity entity) {
        entity.setPortal(new net.minecraft.util.math.BlockPos(entity));
    }

    /** 1.7.10's eating flag: 1.12 has no such flag on entities (it's the active hand for living ones). */
    public static void setEating(Entity entity, boolean eating) {}

    public static boolean isEating(net.minecraft.entity.EntityLivingBase entity) {
        return entity.isHandActive();
    }

    public static void setPath(net.minecraft.entity.EntityCreature creature, @Nullable net.minecraft.pathfinding.Path path) {
        creature.getNavigator().setPath(path, 1.0D);
    }

    // Spawn eggs by 1.7.10's global entity numbers. A mod (Witchery) picks a free number, writes number -> class into
    // IDtoClassMapping, puts new EntityEggInfo(number, colours) into entityEggs, and registers the entity itself after.
    // 1.12 names eggs by the entity's registry name and makes the egg's statistics when it's constructed, so the egg is
    // only noted here and made once the entity has its name (after each loading stage, flushEggs).

    private static final Map<Integer, Class<? extends Entity>> LEGACY_ID_TO_CLASS = new HashMap<>();
    private static final HashMap<Integer, EntityList.EntityEggInfo> LEGACY_EGGS = new HashMap<>();
    private static final Map<Integer, int[]> PENDING_EGGS = new java.util.LinkedHashMap<>();

    /** {@code new EntityEggInfo(number, primary, secondary)}: noted, made later (null is what goes into the 1.7.10 map). */
    @Nullable
    public static EntityList.EntityEggInfo eggInfo(int id, int primary, int secondary) {
        synchronized (PENDING_EGGS) {
            PENDING_EGGS.put(id, new int[]{primary, secondary});
        }
        return null;
    }

    /** 1.7.10's {@code EntityList.entityEggs} (by number): a map of its own; 1.12's (by name) is filled by flushEggs. */
    public static HashMap<Integer, EntityList.EntityEggInfo> legacyEggs() {
        return LEGACY_EGGS;
    }

    /** Makes the eggs noted whose entities now have registry names (once each). */
    public static void flushEggs() {
        synchronized (PENDING_EGGS) {
            for (java.util.Iterator<Map.Entry<Integer, int[]>> it = PENDING_EGGS.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<Integer, int[]> egg = it.next();
                try {
                    Class<? extends Entity> type = LEGACY_ID_TO_CLASS.get(egg.getKey());
                    if (type == null) type = entityClassById(egg.getKey());
                    ResourceLocation name = type == null ? null : EntityList.getKey(type);
                    if (name == null) continue;
                    it.remove();
                    if (EntityList.ENTITY_EGGS.containsKey(name)) continue;
                    EntityList.EntityEggInfo info = new EntityList.EntityEggInfo(name, egg.getValue()[0], egg.getValue()[1]);
                    EntityList.ENTITY_EGGS.put(name, info);
                    net.minecraftforge.fml.common.registry.EntityEntry entry = net.minecraftforge.fml.common.registry.EntityRegistry.getEntry(type);
                    if (entry != null) entry.setEgg(info);
                } catch (RuntimeException | LinkageError e) {
                    it.remove();
                    com.michaelsebero.portium.diagnostics.ProblemReport.record("1.7.10 spawn egg for entity number " + egg.getKey(), e);
                }
            }
        }
    }

    /** 1.7.10's {@code EntityList.IDtoClassMapping}: 1.12's registry by number, kept, so what a mod writes into it stays. */
    public static Map<Integer, Class<? extends Entity>> idToClass() {
        synchronized (LEGACY_ID_TO_CLASS) {
            for (net.minecraftforge.fml.common.registry.EntityEntry entry : ForgeRegistries.ENTITIES) {
                Class<? extends Entity> type = entry.getEntityClass();
                int id = type == null ? -1 : EntityList.getID(type);
                if (id >= 0) LEGACY_ID_TO_CLASS.putIfAbsent(id, type);
            }
        }
        return LEGACY_ID_TO_CLASS;
    }

    private static final net.minecraft.inventory.EntityEquipmentSlot[] ARMOUR = {net.minecraft.inventory.EntityEquipmentSlot.FEET,
            net.minecraft.inventory.EntityEquipmentSlot.LEGS, net.minecraft.inventory.EntityEquipmentSlot.CHEST, net.minecraft.inventory.EntityEquipmentSlot.HEAD};

    /** 1.7.10's {@code func_130225_q(slot)}: armour by 1.7.10's number, boots first. */
    @Nullable
    public static ItemStack currentArmorOf(net.minecraft.entity.EntityLivingBase entity, int slot) {
        if (slot < 0 || slot >= 4) return null;
        return legacyStack(entity.getItemStackFromSlot(ARMOUR[slot]));
    }

    /** 1.7.10's {@code EntityLiving.getArmorItemForSlot(slot, tier)}: slot 4 is the helmet, 1 the boots. */
    @Nullable
    public static Item armorItemForSlot(int slot, int tier) {
        if (slot < 1 || slot > 4) return null;
        return net.minecraft.entity.EntityLiving.getArmorByChance(ARMOUR[slot - 1], tier);
    }

    /** 1.7.10's {@code getLastActiveItems()}: the held item, then the armour, boots first. */
    public static ItemStack[] equipment(net.minecraft.entity.EntityLivingBase entity) {
        ItemStack[] items = new ItemStack[5];
        items[0] = legacyStack(entity.getHeldItemMainhand());
        for (int i = 0; i < 4; i++) items[i + 1] = legacyStack(entity.getItemStackFromSlot(ARMOUR[i]));
        return items;
    }

    public static net.minecraft.entity.item.EntityItemFrame itemFrame(net.minecraft.world.World world, int x, int y, int z, int direction) {
        return new net.minecraft.entity.item.EntityItemFrame(world, at(x, y, z), net.minecraft.util.EnumFacing.byHorizontalIndex(direction & 3));
    }

    /** Zombie villagers are their own entity in 1.12, and horse kinds their own classes: a no-op. */
    public static void setZombieVillager(Object zombie, boolean villager) {}

    public static void setHorseType(Object horse, int type) {}

    // Players.

    @Nullable
    public static com.michaelsebero.portium.mods107.api.ChunkCoordinates bedLocation(EntityPlayer player) {
        net.minecraft.util.math.BlockPos pos = player.bedLocation;
        return pos == null ? null : new com.michaelsebero.portium.mods107.api.ChunkCoordinates(pos.getX(), pos.getY(), pos.getZ());
    }

    public static void setBedLocation(EntityPlayer player, @Nullable com.michaelsebero.portium.mods107.api.ChunkCoordinates at) {
        player.bedLocation = at == null ? null : at(at.field_71574_a, at.field_71572_b, at.field_71573_c);
    }

    /** 1.7.10's {@code rayTrace(distance, partialTicks)} (1.12's is client-only): the block looked at. */
    @Nullable
    public static net.minecraft.util.math.RayTraceResult rayTrace(Entity entity, double distance, float partialTicks) {
        double x = entity.prevPosX + (entity.posX - entity.prevPosX) * partialTicks;
        double y = entity.prevPosY + (entity.posY - entity.prevPosY) * partialTicks + entity.getEyeHeight();
        double z = entity.prevPosZ + (entity.posZ - entity.prevPosZ) * partialTicks;
        net.minecraft.util.math.Vec3d eyes = new net.minecraft.util.math.Vec3d(x, y, z);
        net.minecraft.util.math.Vec3d look = entity.getLook(partialTicks);
        net.minecraft.util.math.Vec3d end = eyes.add(look.x * distance, look.y * distance, look.z * distance);
        return entity.world.rayTraceBlocks(eyes, end, false, false, true);
    }

    public static boolean isBlocking(EntityPlayer player) {
        return player.isActiveItemStackBlocking();
    }

    public static EntityPlayer.SleepResult sleepInBedAt(EntityPlayer player, int x, int y, int z) {
        return player.trySleep(at(x, y, z));
    }

    public static void displayMerchant(EntityPlayer player, net.minecraft.entity.IMerchant merchant, String name) {
        player.displayVillagerTradeGui(merchant);
    }

    public static void clearItemInUse(EntityPlayer player) {
        player.resetActiveHand();
    }

    public static int clearInventory(net.minecraft.entity.player.InventoryPlayer inventory, @Nullable Item item, int meta) {
        return inventory.clearMatchingItems(item, meta, -1, null);
    }

    // Thrown potions: 1.7.10 named a potion by its damage value, 1.12 by its potion type.

    private static final String[][] POTION_KINDS = {null, {"regeneration", "strong_regeneration", "long_regeneration"}, {"swiftness", "strong_swiftness", "long_swiftness"},
            {"fire_resistance", "fire_resistance", "long_fire_resistance"}, {"poison", "strong_poison", "long_poison"}, {"healing", "strong_healing", "healing"},
            {"night_vision", "night_vision", "long_night_vision"}, null, {"weakness", "weakness", "long_weakness"}, {"strength", "strong_strength", "long_strength"},
            {"slowness", "slowness", "long_slowness"}, {"leaping", "strong_leaping", "long_leaping"}, {"harming", "strong_harming", "harming"},
            {"water_breathing", "water_breathing", "long_water_breathing"}, {"invisibility", "invisibility", "long_invisibility"}, null};

    /** The potion item 1.12 has for a 1.7.10 potion damage value (its kind, strength, length and whether it's thrown). */
    public static ItemStack potionOfDamage(int damage) {
        boolean splash = (damage & 16384) != 0;
        ItemStack stack = new ItemStack(splash ? net.minecraft.init.Items.SPLASH_POTION : net.minecraft.init.Items.POTIONITEM);
        String[] kinds = POTION_KINDS[damage & 15];
        String name = kinds == null ? ((damage & 15) == 0 ? "water" : "awkward") : kinds[(damage & 32) != 0 ? 1 : (damage & 64) != 0 ? 2 : 0];
        net.minecraft.potion.PotionType type = net.minecraft.potion.PotionType.getPotionTypeForName(name);
        return net.minecraft.potion.PotionUtils.addPotionToItemStack(stack, type == null ? net.minecraft.init.PotionTypes.WATER : type);
    }

    public static net.minecraft.entity.projectile.EntityPotion thrownPotion(net.minecraft.world.World world, net.minecraft.entity.EntityLivingBase thrower, int damage) {
        return new net.minecraft.entity.projectile.EntityPotion(world, thrower, potionOfDamage(damage | 16384));
    }

    public static void setPotionDamage(net.minecraft.entity.projectile.EntityPotion potion, int damage) {
        potion.setItem(potionOfDamage(damage | 16384));
    }

    // Items.

    public static boolean canHarvestBlock(Item item, Block block) {
        return item.canHarvestBlock(block.getDefaultState());
    }

    public static int spriteNumber(Item item) {
        return item instanceof net.minecraft.item.ItemBlock ? 0 : 1;
    }

    public static int harvestLevel(Item item, ItemStack stack, String tool) {
        java.lang.reflect.Method own = legacy(item, "getHarvestLevel", ItemStack.class, String.class);
        if (own != null) return (Integer) invoke(own, item, stack, tool);
        return item.getHarvestLevel(gameStack(stack), tool, null, null);
    }

    public static boolean blockStartBreak(Item item, ItemStack stack, int x, int y, int z, EntityPlayer player) {
        java.lang.reflect.Method own = legacy(item, "onBlockStartBreak", ItemStack.class, int.class, int.class, int.class, EntityPlayer.class);
        if (own != null) return (Boolean) invoke(own, item, stack, x, y, z, player);
        return item.onBlockStartBreak(gameStack(stack), at(x, y, z), player);
    }

    /** 1.7.10's {@code getIconString()}: the texture name the item was given. */
    @Nullable
    /** Items whose own {@code getIconString} is running on this thread (a {@code super.} call in it is the base one). */
    private static final ThreadLocal<java.util.Set<Item>> ICON_STRING = ThreadLocal.withInitial(() -> java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
    private static final java.util.Map<Class<?>, java.util.Optional<java.lang.reflect.Method>> ICON_STRING_METHODS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 1.7.10's {@code getIconString()}: the mod's override if it has one (Thaumcraft's spawn eggs return "spawn_egg" and never set a
     * texture name), else the name {@code setTextureName} gave.
     */
    public static String iconString(Item item) {
        if (!(item instanceof com.michaelsebero.portium.mods107.adapter.LegacyItem107)) return null;
        String base = ((com.michaelsebero.portium.mods107.adapter.LegacyItem107) item).portium$textureName();
        java.lang.reflect.Method override = ICON_STRING_METHODS.computeIfAbsent(item.getClass(), ApiShims107::iconStringOverride).orElse(null);
        if (override == null) return base;
        java.util.Set<Item> running = ICON_STRING.get();
        if (!running.add(item)) return base;
        try {
            Object name = override.invoke(item);
            return name instanceof String ? (String) name : base;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return base;
        } finally {
            running.remove(item);
        }
    }

    private static java.util.Optional<java.lang.reflect.Method> iconStringOverride(Class<?> type) {
        for (Class<?> c = type; c != null && c != Item.class; c = c.getSuperclass()) {
            if (c.getName().startsWith("com.michaelsebero.portium.")) continue;
            try {
                java.lang.reflect.Method method = c.getDeclaredMethod("func_111208_A");
                if (method.getReturnType() != String.class || java.lang.reflect.Modifier.isStatic(method.getModifiers())) continue;
                method.setAccessible(true);
                return java.util.Optional.of(method);
            } catch (NoSuchMethodException | SecurityException ignored) {
            }
        }
        return java.util.Optional.empty();
    }

    /** 1.7.10's {@code ItemDoor.placeDoorBlock(world, x, y, z, rotation, door)}: 1.7.10's rotation is one quarter on from 1.12's facing. */
    public static void placeDoor(net.minecraft.world.World world, int x, int y, int z, int rotation, Block door) {
        net.minecraft.item.ItemDoor.placeDoor(world, at(x, y, z), net.minecraft.util.EnumFacing.byHorizontalIndex((rotation + 3) & 3), door, false);
    }

    public static boolean bonemeal(ItemStack stack, net.minecraft.world.World world, int x, int y, int z, EntityPlayer player) {
        return net.minecraft.item.ItemDye.applyBonemeal(gameStack(stack), world, at(x, y, z), player, net.minecraft.util.EnumHand.MAIN_HAND);
    }

    public static boolean bonemeal(ItemStack stack, net.minecraft.world.World world, int x, int y, int z) {
        return net.minecraft.item.ItemDye.applyBonemeal(gameStack(stack), world, at(x, y, z));
    }

    public static List<net.minecraft.potion.PotionEffect> potionEffects(Object potion, ItemStack stack) {
        return net.minecraft.potion.PotionUtils.getEffectsFromStack(gameStack(stack));
    }

    public static com.google.common.collect.Multimap<String, net.minecraft.entity.ai.attributes.AttributeModifier> stackAttributes(ItemStack stack) {
        return stack.getAttributeModifiers(net.minecraft.inventory.EntityEquipmentSlot.MAINHAND);
    }

    /** 1.7.10's {@code stack.tryPlaceItemIntoWorld(...)}: 1.12 uses the stack in the hand, so the stack is held while it's used. */
    public static boolean tryPlaceItem(ItemStack stack, EntityPlayer player, net.minecraft.world.World world, int x, int y, int z, int side, float hx, float hy, float hz) {
        if (stack == null || stack.isEmpty()) return false;
        ItemStack held = player.getHeldItemMainhand();
        boolean swap = held != stack;
        if (swap) player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, stack);
        try {
            return stack.onItemUse(player, world, at(x, y, z), net.minecraft.util.EnumHand.MAIN_HAND, net.minecraft.util.EnumFacing.byIndex(side), hx, hy, hz)
                    == net.minecraft.util.EnumActionResult.SUCCESS;
        } finally {
            if (swap) player.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, held);
        }
    }

    /** 1.7.10's {@code func_92100_c()} (keep the ingredients' NBT): 1.12's crafting always does. */
    public static net.minecraft.item.crafting.ShapedRecipes copyNbtRecipe(net.minecraft.item.crafting.ShapedRecipes recipe) {
        return recipe;
    }

    public static void writeGameProfile(net.minecraft.nbt.NBTTagCompound tag, com.mojang.authlib.GameProfile profile) {
        net.minecraft.nbt.NBTUtil.writeGameProfile(tag, profile);
    }

    public static String durationString(net.minecraft.potion.PotionEffect effect) {
        // As 1.12's client-only getIsPotionDurationMax / ticksToElapsedTime do it, here for both sides.
        if (effect.getDuration() >= 32767) return "**:**";
        int seconds = effect.getDuration() / 20;
        int minutes = seconds / 60;
        seconds %= 60;
        return minutes + ":" + (seconds < 10 ? "0" : "") + seconds;
    }

    @Nullable
    public static net.minecraft.network.Packet<?> descriptionPacket(net.minecraft.tileentity.TileEntity tile) {
        return tile.getUpdatePacket();
    }

    /** 1.7.10's {@code sign.signText}: a copy (1.12 keeps text components); a whole new array is written back. */
    public static String[] signText(net.minecraft.tileentity.TileEntitySign sign) {
        String[] lines = new String[sign.signText.length];
        for (int i = 0; i < lines.length; i++) lines[i] = sign.signText[i] == null ? "" : sign.signText[i].getUnformattedText();
        return lines;
    }

    public static void setSignText(net.minecraft.tileentity.TileEntitySign sign, String[] lines) {
        for (int i = 0; i < sign.signText.length && lines != null && i < lines.length; i++) {
            sign.signText[i] = new net.minecraft.util.text.TextComponentString(lines[i] == null ? "" : lines[i]);
        }
    }

    // Trading.

    private static boolean sameItem(ItemStack a, ItemStack b) {
        return a.isEmpty() == b.isEmpty() && (a.isEmpty() || a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage());
    }

    /** 1.7.10's {@code hasSameIDsAs}: the same items bought and sold, whatever the counts. */
    public static boolean sameTrade(net.minecraft.village.MerchantRecipe recipe, net.minecraft.village.MerchantRecipe other) {
        return sameItem(recipe.getItemToBuy(), other.getItemToBuy()) && sameItem(recipe.getItemToSell(), other.getItemToSell())
                && sameItem(recipe.getSecondItemToBuy(), other.getSecondItemToBuy());
    }

    /** 1.7.10's {@code addToListWithCheck}: a trade replaces the one for the same items, or is added. */
    public static void addTrade(net.minecraft.village.MerchantRecipeList list, net.minecraft.village.MerchantRecipe recipe) {
        for (int i = 0; i < list.size(); i++) {
            if (sameTrade(recipe, list.get(i))) {
                list.set(i, recipe);
                return;
            }
        }
        list.add(recipe);
    }

    @Nullable
    public static net.minecraft.village.VillageDoorInfo nearestDoor(net.minecraft.village.Village village, int x, int y, int z) {
        return village.getNearestDoor(at(x, y, z));
    }

    public static int doorInsideX(net.minecraft.village.VillageDoorInfo door) {
        return door.getInsideBlockPos().getX();
    }

    public static int doorInsideZ(net.minecraft.village.VillageDoorInfo door) {
        return door.getInsideBlockPos().getZ();
    }

    // The world.

    public static void markForRender(net.minecraft.world.World world, int x, int y, int z) {
        net.minecraft.util.math.BlockPos pos = at(x, y, z);
        world.markBlockRangeForRenderUpdate(pos, pos);
    }

    public static int topSolidOrLiquid(net.minecraft.world.World world, int x, int z) {
        return world.getTopSolidOrLiquidBlock(at(x, 0, z)).getY();
    }

    @Nullable
    public static net.minecraft.pathfinding.Path pathTo(net.minecraft.world.World world, Entity entity, int x, int y, int z, float range, boolean doors, boolean blocked,
                                                       boolean water, boolean swim) {
        if (!(entity instanceof net.minecraft.entity.EntityLiving)) return null;
        return ((net.minecraft.entity.EntityLiving) entity).getNavigator().getPathToXYZ(x + 0.5D, y, z + 0.5D);
    }

    @Nullable
    public static EntityPlayer closestVulnerablePlayer(net.minecraft.world.World world, double x, double y, double z, double distance) {
        return world.getNearestAttackablePlayer(x, y, z, distance, distance, null, null);
    }

    public static void broadcastSound(net.minecraft.world.World world, int id, int x, int y, int z, int data) {
        world.playBroadcastSound(id, at(x, y, z), data);
    }

    public static net.minecraft.world.WorldProvider providerFor(int dimension) {
        return net.minecraftforge.common.DimensionManager.createProviderFor(dimension);
    }

    public static float temperature(net.minecraft.world.biome.Biome biome, int x, int y, int z) {
        return biome.getTemperature(at(x, y, z));
    }

    public static void storageSetBlock(net.minecraft.world.chunk.storage.ExtendedBlockStorage storage, int x, int y, int z, Block block) {
        storage.set(x, y, z, block.getDefaultState());
    }

    @SuppressWarnings("deprecation")
    public static void storageSetMeta(net.minecraft.world.chunk.storage.ExtendedBlockStorage storage, int x, int y, int z, int meta) {
        Block block = storage.get(x, y, z).getBlock();
        storage.set(x, y, z, block.getStateFromMeta(meta));
    }

    /** 1.7.10's {@code ChunkProviderServer.currentChunkProvider}: in 1.12 the server provider answers the same questions. */
    public static net.minecraft.world.chunk.IChunkProvider serverProviderItself(net.minecraft.world.gen.ChunkProviderServer provider) {
        return provider;
    }

    private static java.lang.reflect.Field netherBridge;

    @Nullable
    public static net.minecraft.world.gen.structure.MapGenNetherBridge netherBridge(net.minecraft.world.gen.ChunkGeneratorHell generator) {
        try {
            if (netherBridge == null) {
                for (java.lang.reflect.Field field : net.minecraft.world.gen.ChunkGeneratorHell.class.getDeclaredFields()) {
                    if (field.getType() == net.minecraft.world.gen.structure.MapGenNetherBridge.class) {
                        field.setAccessible(true);
                        netherBridge = field;
                    }
                }
            }
            return netherBridge == null ? null : (net.minecraft.world.gen.structure.MapGenNetherBridge) netherBridge.get(generator);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static boolean generate(net.minecraft.world.gen.feature.WorldGenerator generator, net.minecraft.world.World world, java.util.Random random, int x, int y, int z) {
        return generator.generate(world, random, at(x, y, z));
    }

    @SuppressWarnings("deprecation")
    public static net.minecraft.world.gen.feature.WorldGenMegaJungle megaJungle(boolean notify, int base, int extra, int woodMeta, int leavesMeta) {
        return new net.minecraft.world.gen.feature.WorldGenMegaJungle(notify, base, extra, net.minecraft.init.Blocks.LOG.getStateFromMeta(woodMeta),
                net.minecraft.init.Blocks.LEAVES.getStateFromMeta(leavesMeta));
    }

    @SuppressWarnings("deprecation")
    public static net.minecraft.world.gen.feature.WorldGenTrees trees(boolean notify, int height, int woodMeta, int leavesMeta, boolean vines) {
        return new net.minecraft.world.gen.feature.WorldGenTrees(notify, height, net.minecraft.init.Blocks.LOG.getStateFromMeta(woodMeta),
                net.minecraft.init.Blocks.LEAVES.getStateFromMeta(leavesMeta), vines);
    }

    public static int boxCenterX(net.minecraft.world.gen.structure.StructureBoundingBox box) {
        return box.minX + (box.maxX - box.minX + 1) / 2;
    }

    public static int boxCenterZ(net.minecraft.world.gen.structure.StructureBoundingBox box) {
        return box.minZ + (box.maxZ - box.minZ + 1) / 2;
    }

    public static boolean boxContains(net.minecraft.world.gen.structure.StructureBoundingBox box, int x, int y, int z) {
        return box.isVecInside(new net.minecraft.util.math.Vec3i(x, y, z));
    }

    // Village pieces: 1.7.10 made them with a facing number, 1.12 with a facing.

    private static final Map<Class<?>, java.lang.reflect.Method> PIECE_MAKERS = new java.util.concurrent.ConcurrentHashMap<>();

    @Nullable
    private static Object villagePiece(Class<?> type, net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces, java.util.Random random,
                                       int x, int y, int z, int facing, int depth) {
        java.lang.reflect.Method maker = PIECE_MAKERS.computeIfAbsent(type, kind -> {
            for (java.lang.reflect.Method method : kind.getDeclaredMethods()) {
                Class<?>[] params = method.getParameterTypes();
                if (java.lang.reflect.Modifier.isStatic(method.getModifiers()) && kind.isAssignableFrom(method.getReturnType()) && params.length == 8
                        && params[6] == net.minecraft.util.EnumFacing.class) {
                    method.setAccessible(true);
                    return method;
                }
            }
            return null;
        });
        if (maker == null) return null;
        try {
            return maker.invoke(null, start, pieces, random, x, y, z, net.minecraft.util.EnumFacing.byHorizontalIndex(facing & 3), depth);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.Church villagePieceChurch(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.Church) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.Church.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.Field1 villagePieceField1(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.Field1) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.Field1.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.Field2 villagePieceField2(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.Field2) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.Field2.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.Hall villagePieceHall(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.Hall) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.Hall.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.House1 villagePieceHouse1(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.House1) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.House1.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.House2 villagePieceHouse2(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.House2) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.House2.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.House3 villagePieceHouse3(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.House3) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.House3.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.House4Garden villagePieceHouse4Garden(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.House4Garden) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.House4Garden.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static net.minecraft.world.gen.structure.StructureVillagePieces.WoodHut villagePieceWoodHut(net.minecraft.world.gen.structure.StructureVillagePieces.Start start, List pieces,
            java.util.Random random, int x, int y, int z, int facing, int depth) {
        return (net.minecraft.world.gen.structure.StructureVillagePieces.WoodHut) villagePiece(net.minecraft.world.gen.structure.StructureVillagePieces.WoodHut.class, start, pieces, random, x, y, z, facing, depth);
    }

    public static boolean villageInDesert(Object start) {
        if (!(start instanceof net.minecraft.world.gen.structure.StructureVillagePieces.Start)) return false;
        net.minecraft.world.biome.Biome biome = ((net.minecraft.world.gen.structure.StructureVillagePieces.Start) start).biome;
        return biome != null && net.minecraftforge.common.BiomeDictionary.hasType(biome, BiomeDictionary.Type.SANDY);
    }

    private static final Map<Class<?>, java.util.Optional<java.lang.reflect.Method>> PLACERS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 1.7.10's {@code placeDoorAtCurrentPosition(world, box, random, x, y, z, meta)}: an oak door's two halves, placed as 1.7.10 did with its
     * {@code placeBlockAtCurrentPosition} (the piece's own, from StructureComponent107), the lower half with the meta given.
     */
    public static void placeDoor(Object piece, net.minecraft.world.World world, net.minecraft.world.gen.structure.StructureBoundingBox box, java.util.Random random,
                                 int x, int y, int z, int meta) {
        java.lang.reflect.Method placer = PLACERS.computeIfAbsent(piece.getClass(), type -> {
            for (Class<?> up = type; up != null; up = up.getSuperclass()) {
                try {
                    java.lang.reflect.Method method = up.getDeclaredMethod("func_151550_a", net.minecraft.world.World.class, Block.class, int.class, int.class, int.class, int.class,
                            net.minecraft.world.gen.structure.StructureBoundingBox.class);
                    method.setAccessible(true);
                    return java.util.Optional.of(method);
                } catch (NoSuchMethodException ignored) {
                }
            }
            return java.util.Optional.empty();
        }).orElse(null);
        if (placer == null) return;
        invoke(placer, piece, world, net.minecraft.init.Blocks.OAK_DOOR, meta, x, y, z, box);
        invoke(placer, piece, world, net.minecraft.init.Blocks.OAK_DOOR, 8, x, y + 1, z, box);
    }

    // Forge's plant and shear interfaces, with world positions as three numbers.

    @SuppressWarnings("deprecation")
    public static int plantMeta(net.minecraftforge.common.IPlantable plant, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        java.lang.reflect.Method own = legacy(plant, "getPlantMetadata", net.minecraft.world.IBlockAccess.class, int.class, int.class, int.class);
        if (own != null) return (Integer) invoke(own, plant, world, x, y, z);
        net.minecraft.block.state.IBlockState state = plant.getPlant(world, at(x, y, z));
        return state.getBlock().getMetaFromState(state);
    }

    public static net.minecraftforge.common.EnumPlantType plantType(net.minecraftforge.common.IPlantable plant, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        java.lang.reflect.Method own = legacy(plant, "getPlantType", net.minecraft.world.IBlockAccess.class, int.class, int.class, int.class);
        if (own != null) return (net.minecraftforge.common.EnumPlantType) invoke(own, plant, world, x, y, z);
        return plant.getPlantType(world, at(x, y, z));
    }

    public static boolean isShearable(net.minecraftforge.common.IShearable shearable, ItemStack stack, net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        java.lang.reflect.Method own = legacy(shearable, "isShearable", ItemStack.class, net.minecraft.world.IBlockAccess.class, int.class, int.class, int.class);
        if (own != null) return (Boolean) invoke(own, shearable, stack, world, x, y, z);
        return shearable.isShearable(gameStack(stack), world, at(x, y, z));
    }

    @SuppressWarnings("unchecked")
    public static ArrayList<ItemStack> onSheared(net.minecraftforge.common.IShearable shearable, ItemStack stack, net.minecraft.world.IBlockAccess world, int x, int y, int z, int fortune) {
        java.lang.reflect.Method own = legacy(shearable, "onSheared", ItemStack.class, net.minecraft.world.IBlockAccess.class, int.class, int.class, int.class, int.class);
        if (own != null) return (ArrayList<ItemStack>) invoke(own, shearable, stack, world, x, y, z, fortune);
        return new ArrayList<>(shearable.onSheared(gameStack(stack), world, at(x, y, z), fortune));
    }

    // Events.

    public static net.minecraft.util.text.TextComponentTranslation chatComponent(net.minecraftforge.event.ServerChatEvent event) {
        net.minecraft.util.text.ITextComponent component = event.getComponent();
        if (component instanceof net.minecraft.util.text.TextComponentTranslation) return (net.minecraft.util.text.TextComponentTranslation) component;
        return new net.minecraft.util.text.TextComponentTranslation("chat.type.text", event.getUsername(), component == null ? event.getMessage() : component);
    }

    public static void setChatComponent(net.minecraftforge.event.ServerChatEvent event, net.minecraft.util.text.TextComponentTranslation component) {
        event.setComponent(component);
    }

    public static int sleepX(net.minecraftforge.event.entity.player.PlayerSleepInBedEvent event) { return event.getPos().getX(); }
    public static int sleepY(net.minecraftforge.event.entity.player.PlayerSleepInBedEvent event) { return event.getPos().getY(); }
    public static int sleepZ(net.minecraftforge.event.entity.player.PlayerSleepInBedEvent event) { return event.getPos().getZ(); }

    public static boolean saplingGrowTree(net.minecraft.world.World world, java.util.Random random, int x, int y, int z) {
        return net.minecraftforge.event.terraingen.TerrainGen.saplingGrowTree(world, random, at(x, y, z));
    }

    @SuppressWarnings("deprecation")
    public static net.minecraftforge.event.world.BlockEvent.BreakEvent breakEvent(int x, int y, int z, net.minecraft.world.World world, Block block, int meta, EntityPlayer player) {
        return new net.minecraftforge.event.world.BlockEvent.BreakEvent(world, at(x, y, z), block.getStateFromMeta(meta), player);
    }

    public static Block dropsBlock(net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent event) {
        return event.getState().getBlock();
    }

    public static int dropsMeta(net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent event) {
        return event.getState().getBlock().getMetaFromState(event.getState());
    }

    private ApiShims107() {}
}

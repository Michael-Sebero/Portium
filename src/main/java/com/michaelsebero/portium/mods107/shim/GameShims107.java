package com.michaelsebero.portium.mods107.shim;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Forge 1.7.10's {@code GameRegistry}: registrations made while a mod loads, which 1.12 takes only when its registry events fire.
 * They're kept and given to the events.
 */
public final class GameShims107 {

    private static final List<Item> ITEMS = new ArrayList<>();
    private static final List<Block> BLOCKS = new ArrayList<>();
    /** Gui handlers by the mod object that registered them. */
    private static final Map<Object, IGuiHandler> GUI_HANDLERS = new IdentityHashMap<>();

    /** The id of the mod whose code is running (what 1.7.10's {@code Loader.activeModContainer()} said), lower-cased. */
    private static String current = "portium107";
    private static final List<net.minecraft.item.crafting.IRecipe> RECIPES = new ArrayList<>();
    private static int recipeCount;

    private static final net.minecraft.enchantment.Enchantment[] ENCHANTMENTS = new net.minecraft.enchantment.Enchantment[256];

    /** A mod's enchantment made with its id. */
    public static void keepEnchantment(int id, net.minecraft.enchantment.Enchantment enchantment) {
        if (id >= 0 && id < ENCHANTMENTS.length) ENCHANTMENTS[id] = enchantment;
    }

    /** {@code Enchantment.enchantmentsList}: by id, 1.12's in the ids they had. */
    public static net.minecraft.enchantment.Enchantment[] enchantmentList() {
        for (net.minecraft.enchantment.Enchantment enchantment : net.minecraft.enchantment.Enchantment.REGISTRY) {
            int id = net.minecraft.enchantment.Enchantment.getEnchantmentID(enchantment);
            if (id >= 0 && id < ENCHANTMENTS.length && ENCHANTMENTS[id] == null) ENCHANTMENTS[id] = enchantment;
        }
        return ENCHANTMENTS;
    }

    public static List<Block> registeredBlocks() {
        return BLOCKS;
    }

    public static List<Item> registeredItems() {
        return ITEMS;
    }

    private static String currentOriginal = "portium107";

    public static void setCurrent(String modid) {
        current = modid.toLowerCase(java.util.Locale.ROOT);
        currentOriginal = modid;
    }

    /** The current mod's id as it gave it ("Thaumcraft"). */
    public static String currentOriginal() {
        return currentOriginal;
    }

    /**
     * {@code event.getSuggestedConfigurationFile()} of a 1.7.10 mod: its own {@code config/<modid>.cfg}, as 1.7.10 gave it.
     * The event the mods get is Portium's, whose suggestion is Portium's own file (Thaumcraft's settings went there).
     */
    public static java.io.File suggestedConfig(net.minecraftforge.fml.common.event.FMLPreInitializationEvent event) {
        return new java.io.File(event.getModConfigurationDirectory(), currentOriginal + ".cfg");
    }

    /** {@code event.getSourceFile()} of a 1.7.10 mod: its own jar. */
    public static java.io.File sourceFile(net.minecraftforge.fml.common.event.FMLPreInitializationEvent event) {
        java.io.File jar = com.michaelsebero.portium.mods107.Mods107.sourceOf(currentOriginal);
        return jar != null ? jar : event.getSourceFile();
    }

    public static String current() {
        return current;
    }

    /** {@code GameRegistry.registerItem(item, name)}. */
    public static Item registerItem(Item item, String name) {
        return registerItem(item, name, current);
    }

    /** {@code GameRegistry.registerBlock(block, name)}: the block and its item. */
    public static Block registerBlock(Block block, String name) {
        return registerBlock(block, net.minecraft.item.ItemBlock.class, name);
    }

    /** {@code GameRegistry.registerBlock(block, itemClass, name)}. */
    public static Block registerBlock(Block block, Class<? extends net.minecraft.item.ItemBlock> itemClass, String name) {
        return registerBlock(block, itemClass, name, new Object[0]);
    }

    /**
     * {@code GameRegistry.registerBlock(block, itemClass, name, itemArguments...)}: no item for a null class (as
     * 1.7.10); the item made by the constructor taking the block and the arguments (or the first of them that fit, for
     * one 1.12 takes fewer of: an ItemSlab's flag).
     */
    public static Block registerBlock(Block block, Class<? extends net.minecraft.item.ItemBlock> itemClass, String name, Object[] arguments) {
        registerBlock(block, name, current);
        if (itemClass == null) return block;
        try {
            net.minecraft.item.ItemBlock item = makeItemBlock(itemClass, block, arguments == null ? new Object[0] : arguments);
            item.setRegistryName(block.getRegistryName());
            addItem(item);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("The item of block " + name + " (" + itemClass.getName() + ")", e);
        }
        return block;
    }

    private static net.minecraft.item.ItemBlock makeItemBlock(Class<? extends net.minecraft.item.ItemBlock> type, Block block, Object[] arguments)
            throws ReflectiveOperationException {
        for (int given = arguments.length; given >= 0; given--) {
            for (java.lang.reflect.Constructor<?> constructor : type.getConstructors()) {
                Class<?>[] parameters = constructor.getParameterTypes();
                if (parameters.length != given + 1 || !parameters[0].isInstance(block)) continue;
                boolean fits = true;
                for (int i = 0; i < given && fits; i++) fits = arguments[i] == null ? !parameters[i + 1].isPrimitive() : box(parameters[i + 1]).isInstance(arguments[i]);
                if (!fits) continue;
                Object[] values = new Object[given + 1];
                values[0] = block;
                System.arraycopy(arguments, 0, values, 1, given);
                return (net.minecraft.item.ItemBlock) constructor.newInstance(values);
            }
        }
        throw new NoSuchMethodException(type.getName() + ".<init>(Block, " + arguments.length + " more)");
    }

    private static Class<?> box(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == boolean.class) return Boolean.class;
        if (type == int.class) return Integer.class;
        if (type == float.class) return Float.class;
        if (type == double.class) return Double.class;
        if (type == long.class) return Long.class;
        if (type == short.class) return Short.class;
        if (type == byte.class) return Byte.class;
        return Character.class;
    }

    /** {@code GameRegistry.addRecipe(recipe)}. */
    public static void addRecipe(net.minecraft.item.crafting.IRecipe recipe) {
        RECIPES.add(recipe);
        if (recipes != null) registerRecipe(recipe);
    }

    /** {@code GameRegistry.addRecipe(result, pattern...)}: a recipe 1.12 can't take is logged and left out, as 1.7.10 did. */
    public static void addRecipe(ItemStack result, Object[] pattern) {
        try {
            addRecipe(new net.minecraftforge.oredict.ShapedOreRecipe(null, result, shapedPattern(pattern)));
        } catch (RuntimeException e) {
            badRecipe(result, e);
        }
    }

    /** {@code GameRegistry.addShapedRecipe(result, pattern...)}. */
    public static net.minecraft.item.crafting.IRecipe addShapedRecipe(ItemStack result, Object[] pattern) {
        net.minecraft.item.crafting.IRecipe recipe;
        try {
            recipe = new net.minecraftforge.oredict.ShapedOreRecipe(null, result, shapedPattern(pattern));
        } catch (RuntimeException e) {
            badRecipe(result, e);
            return null;
        }
        addRecipe(recipe);
        return recipe;
    }

    /** {@code GameRegistry.addShapelessRecipe(result, ingredients...)}. */
    public static void addShapelessRecipe(ItemStack result, Object[] ingredients) {
        try {
            addRecipe(new net.minecraftforge.oredict.ShapelessOreRecipe(null, result, shapelessIngredients(ingredients)));
        } catch (RuntimeException e) {
            badRecipe(result, e);
        }
    }

    /** {@code new ShapedOreRecipe(result, pattern...)}. */
    public static net.minecraftforge.oredict.ShapedOreRecipe shapedOre(ItemStack result, Object[] pattern) {
        return new net.minecraftforge.oredict.ShapedOreRecipe(null, result, shapedPattern(pattern));
    }

    /** {@code new ShapelessOreRecipe(result, ingredients...)}. */
    public static net.minecraftforge.oredict.ShapelessOreRecipe shapelessOre(ItemStack result, Object[] ingredients) {
        return new net.minecraftforge.oredict.ShapelessOreRecipe(null, result, shapelessIngredients(ingredients));
    }

    private static void badRecipe(ItemStack result, RuntimeException e) {
        org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("Left out a 1.7.10 recipe of {} ({}): {}", result, current, e.getMessage());
    }

    /**
     * A 1.7.10 shaped pattern as 1.12 takes it: 1.7.10 left a symbol that names nothing (or a missing item) as an empty
     * slot; 1.12 refuses the recipe. Such symbols become spaces, and keys naming nothing are dropped.
     */
    public static Object[] shapedPattern(Object[] pattern) {
        if (pattern == null) return new Object[0];
        java.util.List<String> rows = new java.util.ArrayList<>();
        java.util.List<Object> rest = new java.util.ArrayList<>();
        int i = 0;
        if (i < pattern.length && pattern[i] instanceof Boolean) rest.add(pattern[i++]);
        if (i < pattern.length && pattern[i] instanceof String[]) {
            for (String row : (String[]) pattern[i++]) rows.add(row);
        } else {
            while (i < pattern.length && pattern[i] instanceof String) rows.add((String) pattern[i++]);
        }
        java.util.Map<Character, Object> keys = new java.util.LinkedHashMap<>();
        for (; i + 1 < pattern.length; i += 2) {
            if (pattern[i] instanceof Boolean) {
                rest.add(pattern[i]);
                i--;
                continue;
            }
            if (pattern[i] instanceof Character && present(pattern[i + 1])) keys.put((Character) pattern[i], pattern[i + 1]);
        }
        java.util.List<Object> out = new java.util.ArrayList<>(rest);
        for (String row : rows) {
            StringBuilder kept = new StringBuilder(row.length());
            for (char c : row.toCharArray()) kept.append(c == ' ' || keys.containsKey(c) ? c : ' ');
            out.add(kept.toString());
        }
        StringBuilder used = new StringBuilder();
        for (String row : rows) used.append(row);
        for (java.util.Map.Entry<Character, Object> key : keys.entrySet()) {
            // 1.7.10 let a key name a symbol no row uses; 1.12 refuses the recipe.
            if (used.indexOf(String.valueOf(key.getKey())) < 0) continue;
            out.add(key.getKey());
            out.add(key.getValue());
        }
        return out.toArray();
    }

    /** A 1.7.10 shapeless list as 1.12 takes it: ingredients naming nothing are left out (1.7.10 skipped them). */
    static Object[] shapelessIngredients(Object[] ingredients) {
        if (ingredients == null) return new Object[0];
        java.util.List<Object> kept = new java.util.ArrayList<>();
        for (Object each : ingredients) if (present(each)) kept.add(each);
        return kept.toArray();
    }

    private static boolean present(Object ingredient) {
        if (ingredient == null) return false;
        if (ingredient instanceof ItemStack) return !((ItemStack) ingredient).isEmpty();
        if (ingredient instanceof Item) return ingredient != net.minecraft.init.Items.AIR;
        if (ingredient instanceof Block) return ingredient != net.minecraft.init.Blocks.AIR;
        return true;
    }

    private static net.minecraftforge.registries.IForgeRegistry<net.minecraft.item.crafting.IRecipe> recipes;

    private static void registerRecipe(net.minecraft.item.crafting.IRecipe recipe) {
        if (recipe.getRegistryName() == null) recipe.setRegistryName(new ResourceLocation("portium107", current + "_recipe_" + (recipeCount++)));
        recipes.register(recipe);
    }

    /** {@code GameRegistry.registerItem(item, name, modid)}. */
    public static Item registerItem(Item item, String name, String modid) {
        item.setRegistryName(new ResourceLocation(modid == null || modid.isEmpty() ? "minecraft" : modid.toLowerCase(java.util.Locale.ROOT), name));
        addItem(item);
        return item;
    }

    public static Block registerBlock(Block block, String name, String modid) {
        block.setRegistryName(new ResourceLocation(modid.toLowerCase(java.util.Locale.ROOT), name));
        addBlock(block);
        return block;
    }

    /** {@code NetworkRegistry.registerGuiHandler(mod, handler)}: kept by mod; {@link #handlerOf} answers. */
    public static void registerGuiHandler(NetworkRegistry registry, Object mod, IGuiHandler handler) {
        GUI_HANDLERS.put(mod, handler);
        if (!GUI_MODS.contains(mod)) GUI_MODS.add(mod);
    }

    /** 1.7.10 mods' screens are opened through Portium's handler, under ids from here: GUI_BASE + the mod's number * 1000 + its own id. */
    public static final int GUI_BASE = 100000;
    private static final List<Object> GUI_MODS = new ArrayList<>();

    /** {@code player.openGui(mod, id, world, x, y, z)}: through Portium's handler (the mod isn't FML's here). */
    public static void openGui(net.minecraft.entity.player.EntityPlayer player, Object mod, int id, net.minecraft.world.World world, int x, int y, int z) {
        if (!GUI_HANDLERS.containsKey(mod)) {
            player.openGui(mod, id, world, x, y, z);
            return;
        }
        int index = GUI_MODS.indexOf(mod);
        if (index < 0) {
            GUI_MODS.add(mod);
            index = GUI_MODS.size() - 1;
        }
        player.openGui(com.michaelsebero.portium.Portium.instance, GUI_BASE + index * 1000 + id, world, x, y, z);
    }

    /** The container or screen of a 1.7.10 mod's GUI id given to Portium's handler. */
    public static Object guiElement(boolean server, int id, net.minecraft.entity.player.EntityPlayer player, net.minecraft.world.World world, int x, int y, int z) {
        int index = (id - GUI_BASE) / 1000;
        // The client may not have seen the mod open one yet: the mods register in the same order on both sides.
        if (index >= GUI_MODS.size()) {
            for (Object mod : GUI_HANDLERS.keySet()) if (!GUI_MODS.contains(mod)) GUI_MODS.add(mod);
        }
        if (index >= GUI_MODS.size()) return null;
        IGuiHandler handler = GUI_HANDLERS.get(GUI_MODS.get(index));
        int own = (id - GUI_BASE) % 1000;
        return server ? handler.getServerGuiElement(own, player, world, x, y, z) : handler.getClientGuiElement(own, player, world, x, y, z);
    }

    public static IGuiHandler handlerOf(Object mod) {
        return GUI_HANDLERS.get(mod);
    }

    /** Hands what was registered to 1.12's registry events. */
    private static boolean itemsDone;
    private static boolean blocksDone;

    /**
     * A 1.7.10 mod's item or block, kept for the registry's event; one registered after that event (Ars Magica 2
     * registers its blocks in init) goes into the registry then and there: 1.12's registries stay open until loading
     * completes.
     */
    private static void addItem(Item item) {
        ITEMS.add(item);
        if (itemsDone) net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.register(item);
    }

    private static void addBlock(Block block) {
        BLOCKS.add(block);
        if (blocksDone) net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.register(block);
    }

    /** A 1.7.10 biome made after the registry's event: registered now (see Events.registerLate). */
    public static void lateBiome(net.minecraft.world.biome.Biome biome) {
        Events.registerLate(biome);
    }

    public static final class Events {

        @SubscribeEvent
        public void items(RegistryEvent.Register<Item> event) {
            for (Item item : ITEMS) event.getRegistry().register(item);
            itemsDone = true;
        }

        @SubscribeEvent
        public void recipes(RegistryEvent.Register<net.minecraft.item.crafting.IRecipe> event) {
            recipes = event.getRegistry();
            for (net.minecraft.item.crafting.IRecipe recipe : RECIPES) registerRecipe(recipe);
        }

        @SubscribeEvent
        public void enchantments(RegistryEvent.Register<net.minecraft.enchantment.Enchantment> event) {
            for (net.minecraft.enchantment.Enchantment enchantment : ENCHANTMENTS) {
                if (!(enchantment instanceof com.michaelsebero.portium.mods107.adapter.Enchantment107)) continue;
                String name = enchantment.getName().replaceFirst("^enchantment\\.", "").toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
                String pack = enchantment.getClass().getName();
                String domain = pack.contains(".") ? pack.substring(0, pack.indexOf('.')).toLowerCase(java.util.Locale.ROOT) : "portium107";
                enchantment.setRegistryName(new ResourceLocation(domain, name));
                event.getRegistry().register(enchantment);
            }
        }

        @SubscribeEvent
        public void biomes(RegistryEvent.Register<net.minecraft.world.biome.Biome> event) {
            for (net.minecraft.world.biome.Biome biome : WorldShims107.keptBiomes()) registerBiome(event.getRegistry(), biome);
            WorldShims107.biomesRegistered();
        }

        private static void registerBiome(net.minecraftforge.registries.IForgeRegistry<net.minecraft.world.biome.Biome> registry, net.minecraft.world.biome.Biome biome) {
            String name = com.michaelsebero.portium.util.SideSafe.biomeName(biome).toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
            String pack = biome.getClass().getName();
            String domain = pack.contains(".") ? pack.substring(0, pack.indexOf('.')).toLowerCase(java.util.Locale.ROOT) : "portium107";
            biome.setRegistryName(new ResourceLocation(domain, name));
            registerAtLegacyId(registry, biome);
        }

        /**
         * A 1.7.10 biome made after the biome registry's event (Ars Magica 2 makes its witchwood forest in init): 1.12's
         * registries stay open until loading completes, so it's registered then and there, as the others were.
         */
        static void registerLate(net.minecraft.world.biome.Biome biome) {
            if (biome.getRegistryName() != null && net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.containsValue(biome)) return;
            registerBiome(net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES, biome);
        }

        /**
         * A 1.7.10 biome at its 1.7.10 id where that's free in 1.12's registry: mods index biomes by that id (biome arrays,
         * chunks' biome bytes, their configs), so the registry's id has to be the same (else Thaumcraft's Outer Lands read
         * back as plains). Elsewhere, wherever the registry puts it.
         */
        private static void registerAtLegacyId(net.minecraftforge.registries.IForgeRegistry<net.minecraft.world.biome.Biome> registry, net.minecraft.world.biome.Biome biome) {
            int id = biome instanceof com.michaelsebero.portium.mods107.adapter.Biome107 ? ((com.michaelsebero.portium.mods107.adapter.Biome107) biome).field_76756_M : -1;
            if (id >= 0 && id < 256 && registry instanceof net.minecraftforge.registries.ForgeRegistry
                    && ((net.minecraftforge.registries.ForgeRegistry<net.minecraft.world.biome.Biome>) registry).getValue(id) == null) {
                try {
                    java.lang.reflect.Method add = net.minecraftforge.registries.ForgeRegistry.class.getDeclaredMethod("add", int.class, net.minecraftforge.registries.IForgeRegistryEntry.class);
                    add.setAccessible(true);
                    add.invoke(registry, id, biome);
                    return;
                } catch (ReflectiveOperationException | RuntimeException e) {
                    org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("Biome {} couldn't take its id {}; it gets another", biome.getRegistryName(), id, e);
                }
            }
            registry.register(biome);
        }

        @SubscribeEvent
        public void potions(RegistryEvent.Register<net.minecraft.potion.Potion> event) {
            for (net.minecraft.potion.Potion potion : PotionShims107.kept()) {
                String name = potion.getName().replaceFirst("^potion\\.", "").toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
                String pack = potion.getClass().getName();
                String domain = pack.contains(".") ? pack.substring(0, pack.indexOf('.')).toLowerCase(java.util.Locale.ROOT) : "portium107";
                potion.setRegistryName(new ResourceLocation(domain, name));
                event.getRegistry().register(potion);
            }
        }

        @SubscribeEvent
        public void blocks(RegistryEvent.Register<Block> event) {
            for (Block block : BLOCKS) event.getRegistry().register(block);
            blocksDone = true;
        }
    }

    private GameShims107() {}
}

package com.michaelsebero.portium.mods107.client;

import com.michaelsebero.portium.mods107.adapter.LegacyBlock107;
import com.michaelsebero.portium.mods107.adapter.LegacyItem107;
import com.michaelsebero.portium.mods107.api.IIcon;
import com.michaelsebero.portium.mods107.api.IIconRegister;
import com.michaelsebero.portium.mods107.api.SimpleIcon107;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The models of the 1.7.10 mods' blocks and items, which 1.7.10 didn't have: each mod's {@code registerIcons} is run with a recorder, and a block becomes a cube
 * of the icons it gives for each side (every state the one model), an item a flat sprite of its first icon. Blocks and items drawn by a mod's own code are
 * these placeholders until their renderers are supported.
 */
@SideOnly(Side.CLIENT)
public final class ClientAssets107 {

    private static final Logger LOGGER = LogManager.getLogger("Portium/1.7.10");

    private final Supplier<List<Block>> blocks;
    private final Supplier<List<Item>> items;

    public ClientAssets107(Supplier<List<Block>> blocks, Supplier<List<Item>> items) {
        this.blocks = blocks;
        this.items = items;
    }

    /** Remembers the icons asked for. */
    private static final class Recorder implements IIconRegister {
        final String folder;
        final List<SimpleIcon107> icons = new ArrayList<>();

        Recorder(String folder) {
            this.folder = folder;
        }

        @Override
        public IIcon func_94245_a(String name) {
            SimpleIcon107 icon = new SimpleIcon107(name, this.folder);
            this.icons.add(icon);
            return icon;
        }
    }

    private static String textureOf(IIcon icon, Recorder recorder, String fallback) {
        if (icon instanceof SimpleIcon107) return ((SimpleIcon107) icon).texture();
        if (!recorder.icons.isEmpty()) return recorder.icons.get(0).texture();
        return fallback;
    }

    /** Every icon the mods registered goes in the blocks' atlas (1.7.10 had an items' atlas too: 1.12 has the one). */
    @SubscribeEvent
    public void stitch(net.minecraftforge.client.event.TextureStitchEvent.Pre event) {
        if (event.getMap() != net.minecraft.client.Minecraft.getMinecraft().getTextureMapBlocks()) return;
        for (String texture : SimpleIcon107.TEXTURES) event.getMap().registerSprite(new ResourceLocation(texture));
    }

    @SubscribeEvent
    public void models(ModelRegistryEvent event) {
        LOGGER.info("Making models for {} blocks and {} items", this.blocks.get().size(), this.items.get().size());
        // 1.7.10 leaves pick their texture (fancy, with holes, or fast, solid) by vanilla leaves' graphics level, which
        // 1.12 only sets when the world renderer loads, after this: set now from the options, as it will be then.
        boolean fancy = net.minecraft.client.Minecraft.getMinecraft().gameSettings.fancyGraphics;
        net.minecraft.init.Blocks.LEAVES.setGraphicsLevel(fancy);
        net.minecraft.init.Blocks.LEAVES2.setGraphicsLevel(fancy);
        for (Block block : this.blocks.get()) {
            if (!(block instanceof LegacyBlock107) || block.getRegistryName() == null) {
                LOGGER.info("No model made for block {} ({})", block.getRegistryName(), block.getClass().getName());
                continue;
            }
            try {
                block(block, (LegacyBlock107) block);
                if (block.getRegistryName().getPath().contains("cosmeticsolid") || block.getRegistryName().getPath().contains("magicallog")) LOGGER.info("Made block model {} {}", block.getRegistryName(), GeneratedAssets107.has(new ResourceLocation(block.getRegistryName().getNamespace(), "blockstates/" + block.getRegistryName().getPath() + ".json")));
            } catch (Throwable t) {
                LOGGER.warn("Couldn't make a model for block {}", block.getRegistryName(), t);
            }
        }
        for (Item item : this.items.get()) {
            if (item instanceof ItemBlock) continue;
            if (!(item instanceof LegacyItem107) || item.getRegistryName() == null) {
                LOGGER.info("No model made for item {} ({})", item.getRegistryName(), item.getClass().getName());
                continue;
            }
            try {
                item(item, (LegacyItem107) item);
            } catch (Throwable t) {
                LOGGER.warn("Couldn't make a model for item {}", item.getRegistryName(), t);
            }
        }
        if (System.getProperty("portium.mods107.assets") != null) GeneratedAssets107.dump(new java.io.File(System.getProperty("portium.mods107.assets")));
    }

    /** The 1.7.10 data values a block or item is drawn for (its meta property's, or 0 alone). */
    private static final int METAS = 16;

    private static void block(Block block, LegacyBlock107 legacy) {
        Recorder recorder = new Recorder("blocks/");
        try {
            legacy.func_149651_a(recorder);
        } catch (Throwable t) {
            LOGGER.debug("registerBlockIcons of {} failed: {}", block.getRegistryName(), t.toString());
        }
        ResourceLocation name = block.getRegistryName();
        boolean metas = block.getDefaultState().getPropertyKeys().contains(com.michaelsebero.portium.mods107.shim.LegacyBlocks107.META);
        // Each data value its own cube of the icons 1.7.10 gives for it (cosmetic blocks are many blocks in one).
        java.util.Map<Integer, String[]> sides = new java.util.LinkedHashMap<>();
        for (int meta = 0; meta < (metas ? METAS : 1); meta++) {
            String[] side = new String[6];
            for (int i = 0; i < 6; i++) {
                IIcon icon = null;
                try {
                    icon = legacy.func_149691_a(i, meta);
                } catch (Throwable ignored) {
                }
                side[i] = textureOf(icon, recorder, "minecraft:blocks/stone");
            }
            sides.put(meta, side);
        }
        int renderType = legacy.func_149645_b();
        // A block drawn by its own code but not as a 3D item (crossed squares: plants) had a flat item.
        boolean flat = renderType == 1;
        GeneratedAssets107.block(name, sides, metas, tinted(block), flat);
        ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                if (!metas) return new ModelResourceLocation(name, "normal");
                return new ModelResourceLocation(name, "meta=" + state.getValue(com.michaelsebero.portium.mods107.shim.LegacyBlocks107.META));
            }
        });
        Item item = Item.getItemFromBlock(block);
        if (item != net.minecraft.init.Items.AIR) {
            List<ModelResourceLocation> variants = new ArrayList<>();
            for (int meta : sides.keySet()) variants.add(new ModelResourceLocation(new ResourceLocation(name.getNamespace(), GeneratedAssets107.itemModelName(name.getPath(), meta, metas)), "inventory"));
            ModelLoader.registerItemVariants(item, variants.toArray(new ResourceLocation[0]));
            ModelLoader.setCustomMeshDefinition(item, stack -> variants.get(Math.max(0, Math.min(stack.getMetadata(), variants.size() - 1))));
            bridge(item, variants);
        }
    }

    /** Held as a tool: 1.7.10's {@code isFull3D} (a sword, tool, hoe, or an item that called setFull3D). */
    private static boolean handheld(Item item) {
        if (item instanceof net.minecraft.item.ItemSword || item instanceof net.minecraft.item.ItemTool || item instanceof net.minecraft.item.ItemHoe) return true;
        try {
            return item.isFull3D();
        } catch (Throwable t) {
            return false;
        }
    }

    private static void item(Item item, LegacyItem107 legacy) {
        Recorder recorder = new Recorder("items/");
        try {
            legacy.func_94581_a(recorder);
        } catch (Throwable t) {
            LOGGER.debug("registerIcons of {} failed: {}", item.getRegistryName(), t.toString());
        }
        ResourceLocation name = item.getRegistryName();
        // Items with subtypes draw each data value with its own icon (Thaumcraft's resources are one item).
        java.util.Map<Integer, ModelResourceLocation> byMeta = new java.util.HashMap<>();
        List<String> base = null;
        boolean passes = multiPass(legacy);
        for (int meta : drawnMetas(item)) {
            IIcon icon = null;
            try {
                icon = legacy.func_77617_a(meta);
            } catch (Throwable ignored) {
            }
            String texture = icon != null ? textureOf(icon, recorder, null) : meta == 0 && !recorder.icons.isEmpty() ? textureOf(null, recorder, null) : null;
            if (meta == 0) {
                if (texture == null && legacy.portium$textureName() != null) texture = new SimpleIcon107(legacy.portium$textureName(), "items/").texture();
                if (texture == null) texture = "minecraft:items/stick";
            }
            List<String> layers = texture == null ? null : layers(item, legacy, meta, texture, passes);
            if (meta == 0) {
                base = layers;
                GeneratedAssets107.item(name, handheld(item), layers.toArray(new String[0]));
                byMeta.put(0, new ModelResourceLocation(name, "inventory"));
            } else if (layers != null && !layers.equals(base)) {
                ResourceLocation model = new ResourceLocation(name.getNamespace(), name.getPath() + "_m" + meta);
                GeneratedAssets107.item(model, handheld(item), layers.toArray(new String[0]));
                byMeta.put(meta, new ModelResourceLocation(model, "inventory"));
            }
        }
        ModelResourceLocation fallback = byMeta.get(0);
        ModelLoader.registerItemVariants(item, byMeta.values().toArray(new ResourceLocation[0]));
        ModelLoader.setCustomMeshDefinition(item, stack -> byMeta.getOrDefault(stack.getMetadata(), fallback));
        bridge(item, byMeta.values());
    }

    /**
     * The data values an item gets models for: 0 alone without subtypes; else 0-63 and every one its sub-items list
     * (Witchery's ingredients go past 150; those past 63 drew as data value 0, the candelabra).
     */
    private static java.util.SortedSet<Integer> drawnMetas(Item item) {
        java.util.SortedSet<Integer> metas = new java.util.TreeSet<>();
        metas.add(0);
        if (!item.getHasSubtypes()) return metas;
        for (int meta = 1; meta < 64; meta++) metas.add(meta);
        try {
            net.minecraft.util.NonNullList<net.minecraft.item.ItemStack> stacks = net.minecraft.util.NonNullList.create();
            item.getSubItems(net.minecraft.creativetab.CreativeTabs.SEARCH, stacks);
            for (net.minecraft.item.ItemStack stack : stacks) {
                if (stack.getItem() == item && stack.getMetadata() >= 0 && stack.getMetadata() < Short.MAX_VALUE) metas.add(stack.getMetadata());
            }
        } catch (Throwable t) {
            LOGGER.debug("sub-items of {} failed: {}", item.getRegistryName(), t.toString());
        }
        return metas;
    }

    /** Whether a 1.7.10 item draws in several passes ({@code requiresMultipleRenderPasses}: dyed armour, brews with an overlay). */
    private static boolean multiPass(LegacyItem107 legacy) {
        try {
            return legacy.func_77623_v();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * The textures of a data value, one per 1.7.10 render pass (Forge's {@code getRenderPasses(meta)}, two by default): each pass's icon whose
     * texture the mod ships (a pass with none is left out rather than drawn as the missing texture), else the one icon.
     */
    private static List<String> layers(Item item, LegacyItem107 legacy, int meta, String texture, boolean multiPass) {
        List<String> layers = new ArrayList<>();
        if (multiPass) {
            int count = 2;
            try {
                java.lang.reflect.Method passes = item.getClass().getMethod("getRenderPasses", int.class);
                if (!passes.getDeclaringClass().getName().startsWith("com.michaelsebero.portium.")) count = Math.max(1, Math.min(4, (Integer) passes.invoke(item, meta)));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            }
            for (int pass = 0; pass < count; pass++) {
                IIcon icon = null;
                try {
                    icon = legacy.func_77618_c(meta, pass);
                } catch (Throwable ignored) {
                }
                if (icon instanceof SimpleIcon107 && exists(((SimpleIcon107) icon).texture())) layers.add(((SimpleIcon107) icon).texture());
            }
        }
        if (layers.isEmpty()) layers.add(texture);
        return layers;
    }

    /** Whether a sprite's texture file is there ({@code ns:items/x} as {@code ns:textures/items/x.png}). */
    private static boolean exists(String sprite) {
        ResourceLocation location = new ResourceLocation(sprite);
        try (net.minecraft.client.resources.IResource ignored = net.minecraft.client.Minecraft.getMinecraft().getResourceManager()
                .getResource(new ResourceLocation(location.getNamespace(), "textures/" + location.getPath() + ".png"))) {
            return true;
        } catch (java.io.IOException | RuntimeException e) {
            return false;
        }
    }

    /** Whether a 1.7.10 block colours itself (overrides {@code colorMultiplier} or {@code getRenderColor}): leaves, grass, plants. */
    static boolean tinted(Block block) {
        return overrides(block.getClass(), "func_149720_d", net.minecraft.world.IBlockAccess.class, int.class, int.class, int.class)
                || overrides(block.getClass(), "func_149741_i", int.class);
    }

    /** Whether a 1.7.10 item colours its stacks ({@code getColorFromItemStack}). */
    static boolean tinted(Item item) {
        return overrides(item.getClass(), "func_82790_a", net.minecraft.item.ItemStack.class, int.class);
    }

    /** Whether the mod's own class (not Portium's adapters) declares the method. */
    private static boolean overrides(Class<?> type, String name, Class<?>... parameters) {
        try {
            return !type.getMethod(name, parameters).getDeclaringClass().getName().startsWith("com.michaelsebero.portium.");
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /** 1.7.10's colour multipliers as 1.12's block and item colours (the tinted models' tint index 0). */
    @SubscribeEvent
    public void blockColors(net.minecraftforge.client.event.ColorHandlerEvent.Block event) {
        int count = 0;
        for (Block block : this.blocks.get()) {
            if (!(block instanceof LegacyBlock107) || !tinted(block)) continue;
            LegacyBlock107 legacy = (LegacyBlock107) block;
            event.getBlockColors().registerBlockColorHandler((state, world, pos, tint) -> {
                try {
                    if (world != null && pos != null) return legacy.func_149720_d(world, pos.getX(), pos.getY(), pos.getZ());
                    return legacy.func_149741_i(state.getBlock().getMetaFromState(state));
                } catch (RuntimeException | LinkageError e) {
                    return 0xFFFFFF;
                }
            }, block);
            count++;
        }
        LOGGER.info("Colours of {} 1.7.10 blocks", count);
    }

    @SubscribeEvent
    public void itemColors(net.minecraftforge.client.event.ColorHandlerEvent.Item event) {
        int count = 0;
        for (Block block : this.blocks.get()) {
            Item item = Item.getItemFromBlock(block);
            if (!(block instanceof LegacyBlock107) || !tinted(block) || item == net.minecraft.init.Items.AIR) continue;
            LegacyBlock107 legacy = (LegacyBlock107) block;
            // 1.7.10's block items took the block's colour for their data value.
            event.getItemColors().registerItemColorHandler((stack, tint) -> {
                try {
                    return item instanceof LegacyItem107 && tinted(item) ? ((LegacyItem107) item).func_82790_a(stack, tint) : legacy.func_149741_i(stack.getMetadata());
                } catch (RuntimeException | LinkageError e) {
                    return 0xFFFFFF;
                }
            }, item);
            count++;
        }
        for (Item item : this.items.get()) {
            if (item instanceof ItemBlock || !(item instanceof LegacyItem107) || !tinted(item)) continue;
            LegacyItem107 legacy = (LegacyItem107) item;
            event.getItemColors().registerItemColorHandler((stack, tint) -> {
                try {
                    return legacy.func_82790_a(stack, tint);
                } catch (RuntimeException | LinkageError e) {
                    return 0xFFFFFF;
                }
            }, item);
            count++;
        }
        LOGGER.info("Colours of {} 1.7.10 items", count);
    }

    /** The item models of 1.7.10 items, by location: wrapped when baked so their item renderers can draw them. */
    private static final java.util.Map<ModelResourceLocation, Item> MODEL_ITEMS = new java.util.HashMap<>();

    /** A 1.7.10 item's models and stack renderer, for its item renderer (ItemRenderers107), if the mod gives it one. */
    private static void bridge(Item item, java.util.Collection<ModelResourceLocation> models) {
        item.setTileEntityItemStackRenderer(new ItemRenderers107.Bridge());
        for (ModelResourceLocation model : models) MODEL_ITEMS.put(model, item);
    }

    @SubscribeEvent
    public void baked(net.minecraftforge.client.event.ModelBakeEvent event) {
        int wrapped = 0;
        for (java.util.Map.Entry<ModelResourceLocation, Item> entry : MODEL_ITEMS.entrySet()) {
            net.minecraft.client.renderer.block.model.IBakedModel model = event.getModelRegistry().getObject(entry.getKey());
            if (model == null || model instanceof ItemRenderers107.Model) continue;
            event.getModelRegistry().putObject(entry.getKey(), new ItemRenderers107.Model(model, entry.getValue()));
            wrapped++;
        }
        LOGGER.info("Item models of 1.7.10 items wrapped for their item renderers: {}", wrapped);
    }
}

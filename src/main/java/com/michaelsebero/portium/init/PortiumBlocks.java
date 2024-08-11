package com.michaelsebero.portium.init;

import com.michaelsebero.portium.PortiumConfig;
import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.block.*;
import com.michaelsebero.portium.block.building.*;
import com.michaelsebero.portium.block.coral.*;
import com.michaelsebero.portium.block.nether.*;
import com.michaelsebero.portium.item.ItemStackableBlock;
import com.michaelsebero.portium.tile.TileEntityConduit;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Portium's blocks. Each group is registered only when {@link PortiumConfig#blocks} has it on; the fields of a group
 * that's off stay null (and its maps empty), so code using a block checks for that first.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PortiumBlocks {

    public static Block BLUE_ICE;
    public static Block BUBBLE_COLUMN;
    public static Block CONDUIT;
    public static Block DRIED_KELP_BLOCK;
    public static Block KELP;
    public static Block KELP_PLANT;
    public static Block SEAGRASS;
    public static Block TALL_SEAGRASS;
    public static Block SEA_PICKLE;
    public static Block TURTLE_EGG;
    public static Block PUMPKIN;

    public static Block RED_MUSHROOM_BLOCK;
    public static Block BROWN_MUSHROOM_BLOCK;
    public static Block MUSHROOM_STEM;

    public static Block SMOOTH_STONE;
    public static Block SMOOTH_SANDSTONE;
    public static Block SMOOTH_RED_SANDSTONE;
    public static Block SMOOTH_QUARTZ;

    public static Block PRISMARINE_STAIRS;
    public static Block PRISMARINE_BRICK_STAIRS;
    public static Block DARK_PRISMARINE_STAIRS;
    public static BlockPortiumSlab PRISMARINE_SLAB;
    public static BlockPortiumSlab PRISMARINE_BRICK_SLAB;
    public static BlockPortiumSlab DARK_PRISMARINE_SLAB;

    /** Buttons, pressure plates and trapdoors of the five non-oak woods. */
    public static final Map<BlockPlanks.EnumType, Block> BUTTONS = new EnumMap<>(BlockPlanks.EnumType.class);
    public static final Map<BlockPlanks.EnumType, Block> PRESSURE_PLATES = new EnumMap<>(BlockPlanks.EnumType.class);
    public static final Map<BlockPlanks.EnumType, Block> TRAPDOORS = new EnumMap<>(BlockPlanks.EnumType.class);

    /** Stripped logs, wood and stripped wood for all six woods. */
    public static final Map<BlockPlanks.EnumType, Block> STRIPPED_LOGS = new EnumMap<>(BlockPlanks.EnumType.class);
    public static final Map<BlockPlanks.EnumType, Block> WOOD = new EnumMap<>(BlockPlanks.EnumType.class);
    public static final Map<BlockPlanks.EnumType, Block> STRIPPED_WOOD = new EnumMap<>(BlockPlanks.EnumType.class);

    // 1.16's Nether.
    public static Block CRIMSON_NYLIUM;
    public static Block WARPED_NYLIUM;
    public static Block CRIMSON_STEM;
    public static Block WARPED_STEM;
    public static Block STRIPPED_CRIMSON_STEM;
    public static Block STRIPPED_WARPED_STEM;
    public static Block CRIMSON_HYPHAE;
    public static Block WARPED_HYPHAE;
    public static Block STRIPPED_CRIMSON_HYPHAE;
    public static Block STRIPPED_WARPED_HYPHAE;
    public static Block WARPED_WART_BLOCK;
    public static Block SHROOMLIGHT;
    public static Block CRIMSON_FUNGUS;
    public static Block WARPED_FUNGUS;
    public static Block CRIMSON_ROOTS;
    public static Block WARPED_ROOTS;
    public static Block NETHER_SPROUTS;
    public static Block WEEPING_VINES;
    public static Block WEEPING_VINES_PLANT;
    public static Block TWISTING_VINES;
    public static Block TWISTING_VINES_PLANT;
    public static Block SOUL_SOIL;
    public static Block SOUL_FIRE;
    public static Block BASALT;
    public static Block POLISHED_BASALT;
    public static Block BLACKSTONE;
    public static Block GILDED_BLACKSTONE;
    public static Block NETHER_GOLD_ORE;
    public static Block ANCIENT_DEBRIS;
    public static Block NETHERITE_BLOCK;
    public static Block SMITHING_TABLE;
    public static Block CRYING_OBSIDIAN;

    public static final Map<CoralType, Block> CORAL_BLOCKS = new EnumMap<>(CoralType.class);
    public static final Map<CoralType, Block> DEAD_CORAL_BLOCKS = new EnumMap<>(CoralType.class);
    public static final Map<CoralType, Block> CORALS = new EnumMap<>(CoralType.class);
    public static final Map<CoralType, Block> DEAD_CORALS = new EnumMap<>(CoralType.class);
    public static final Map<CoralType, Block> CORAL_FANS = new EnumMap<>(CoralType.class);
    public static final Map<CoralType, Block> DEAD_CORAL_FANS = new EnumMap<>(CoralType.class);

    /** Blocks that get an item, and how to make it. Filled during block registration, read by {@link PortiumItems}. */
    static final Map<Block, Function<Block, Item>> ITEM_BLOCKS = new LinkedHashMap<>();
    private static final List<Block> ALL = new ArrayList<>();

    public static List<Block> all() {
        return Collections.unmodifiableList(ALL);
    }

    private static java.util.Set<Block> ownSet;

    /** Whether a block is one of Portium's (whatever namespace its id took). */
    public static boolean isOwn(Block block) {
        if (ownSet == null || ownSet.size() != ALL.size()) {
            java.util.Set<Block> set = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
            set.addAll(ALL);
            ownSet = set;
        }
        return ownSet.contains(block);
    }

    private static boolean registered;

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        registerBlocks(event.getRegistry());
    }

    /**
     * Registers Portium's blocks, once: at construction ({@link com.michaelsebero.portium.Portium#construct}), so
     * newer mods' code that runs as they load (static initialisers naming {@code Blocks.CRYING_OBSIDIAN}) finds them,
     * as 1.16 mods find vanilla's blocks there. Forge 1.12 doesn't lock its registries before the registry events.
     */
    public static synchronized void registerBlocks(IForgeRegistry<Block> registry) {
        if (registered) return;
        registered = true;

        PortiumConfig.Blocks enabled = PortiumConfig.blocks;
        // Each switch registers a group that belongs together; fields of groups that are off stay null.
        if (enabled.blueIce) BLUE_ICE = register(registry, "blue_ice", new BlockBlueIce());
        if (enabled.bubbleColumns) BUBBLE_COLUMN = registerNoItem(registry, "bubble_column", new BlockBubbleColumn());
        if (enabled.conduit) {
            CONDUIT = register(registry, "conduit", new BlockConduit());
            GameRegistry.registerTileEntity(TileEntityConduit.class, new ResourceLocation(Tags.MOD_ID, "conduit"));
        }
        if (enabled.kelp) {
            DRIED_KELP_BLOCK = register(registry, "dried_kelp_block", new BlockDriedKelp());
            KELP = register(registry, "kelp", new BlockKelp());
            KELP_PLANT = registerNoItem(registry, "kelp_plant", new BlockKelpPlant());
        }
        if (enabled.seagrass) {
            SEAGRASS = register(registry, "seagrass", new BlockSeagrass());
            TALL_SEAGRASS = registerNoItem(registry, "tall_seagrass", new BlockTallSeagrass());
        }
        if (enabled.seaPickles) SEA_PICKLE = register(registry, "sea_pickle", new BlockSeaPickle(), ItemStackableBlock::new);
        if (enabled.turtleEggs) TURTLE_EGG = register(registry, "turtle_egg", new BlockTurtleEgg(), ItemStackableBlock::new);
        if (enabled.uncarvedPumpkin) PUMPKIN = register(registry, "pumpkin", new BlockUncarvedPumpkin());

        if (enabled.mushroomBlocks) {
            RED_MUSHROOM_BLOCK = register(registry, "red_mushroom_block", new BlockMushroomFaces(MapColor.RED, Blocks.RED_MUSHROOM));
            BROWN_MUSHROOM_BLOCK = register(registry, "brown_mushroom_block", new BlockMushroomFaces(MapColor.DIRT, Blocks.BROWN_MUSHROOM));
            MUSHROOM_STEM = register(registry, "mushroom_stem", new BlockMushroomFaces(MapColor.CLOTH, null));
        }

        if (enabled.smoothStone) {
            SMOOTH_STONE = register(registry, "smooth_stone", BlockSimple.stone(MapColor.STONE));
            SMOOTH_SANDSTONE = register(registry, "smooth_sandstone", BlockSimple.stone(MapColor.SAND));
            SMOOTH_RED_SANDSTONE = register(registry, "smooth_red_sandstone", BlockSimple.stone(MapColor.ADOBE));
            SMOOTH_QUARTZ = register(registry, "smooth_quartz", BlockSimple.stone(MapColor.QUARTZ));
        }

        if (enabled.prismarineStairsAndSlabs) {
            PRISMARINE_STAIRS = register(registry, "prismarine_stairs", new BlockPortiumStairs(Blocks.PRISMARINE.getStateFromMeta(0)));
            PRISMARINE_BRICK_STAIRS = register(registry, "prismarine_brick_stairs", new BlockPortiumStairs(Blocks.PRISMARINE.getStateFromMeta(1)));
            DARK_PRISMARINE_STAIRS = register(registry, "dark_prismarine_stairs", new BlockPortiumStairs(Blocks.PRISMARINE.getStateFromMeta(2)));
            PRISMARINE_SLAB = registerSlab(registry, "prismarine_slab", MapColor.CYAN);
            PRISMARINE_BRICK_SLAB = registerSlab(registry, "prismarine_brick_slab", MapColor.DIAMOND);
            DARK_PRISMARINE_SLAB = registerSlab(registry, "dark_prismarine_slab", MapColor.DIAMOND);
        }

        for (BlockPlanks.EnumType wood : BlockPlanks.EnumType.values()) {
            String name = wood.getName();
            if (wood != BlockPlanks.EnumType.OAK) {
                if (enabled.woodenButtonsAndPressurePlates) {
                    BUTTONS.put(wood, register(registry, name + "_button", new BlockWoodButton()));
                    PRESSURE_PLATES.put(wood, register(registry, name + "_pressure_plate", new BlockWoodPressurePlate(wood.getMapColor())));
                }
                if (enabled.woodenTrapdoors) TRAPDOORS.put(wood, register(registry, name + "_trapdoor", new BlockWoodTrapDoor(wood.getMapColor())));
            }
            if (enabled.strippedLogsAndWood) {
                STRIPPED_LOGS.put(wood, register(registry, "stripped_" + name + "_log", new BlockPortiumLog(wood.getMapColor())));
                WOOD.put(wood, register(registry, name + "_wood", new BlockPortiumLog(barkColor(wood))));
                STRIPPED_WOOD.put(wood, register(registry, "stripped_" + name + "_wood", new BlockPortiumLog(wood.getMapColor())));
            }
        }

        registerNether(registry, enabled);
        registerLights(registry, enabled);
        registerPlants(registry, enabled);
        registerWorkstations(registry, enabled);
        if (enabled.stoneVariants) registerStoneVariants(registry);
        if (enabled.woodSigns) registerWoodSigns(registry);
        if (!SIGNS.isEmpty()) {
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityPortiumSign.class, new ResourceLocation(Tags.MOD_ID, "sign"));
        }

        if (enabled.coral) {
            for (CoralType type : CoralType.values()) {
                String name = type.getName();
                Block deadBlock = register(registry, "dead_" + name + "_coral_block", new BlockCoralBlock(type, null));
                DEAD_CORAL_BLOCKS.put(type, deadBlock);
                CORAL_BLOCKS.put(type, register(registry, name + "_coral_block", new BlockCoralBlock(type, deadBlock)));
                Block deadCoral = register(registry, "dead_" + name + "_coral", new BlockCoralPlant(type, null));
                DEAD_CORALS.put(type, deadCoral);
                CORALS.put(type, register(registry, name + "_coral", new BlockCoralPlant(type, deadCoral)));
                Block deadFan = register(registry, "dead_" + name + "_coral_fan", new BlockCoralFan(type, null));
                DEAD_CORAL_FANS.put(type, deadFan);
                CORAL_FANS.put(type, register(registry, name + "_coral_fan", new BlockCoralFan(type, deadFan)));
            }
        }
    }

    private static void registerNether(IForgeRegistry<Block> registry, PortiumConfig.Blocks enabled) {
        if (enabled.netherForests) {
            CRIMSON_NYLIUM = register(registry, "crimson_nylium", new BlockNylium(MapColor.RED, false));
            WARPED_NYLIUM = register(registry, "warped_nylium", new BlockNylium(MapColor.CYAN, true));
            CRIMSON_STEM = register(registry, "crimson_stem", new BlockNetherStem(MapColor.MAGENTA));
            WARPED_STEM = register(registry, "warped_stem", new BlockNetherStem(MapColor.CYAN));
            STRIPPED_CRIMSON_STEM = register(registry, "stripped_crimson_stem", new BlockNetherStem(MapColor.MAGENTA));
            STRIPPED_WARPED_STEM = register(registry, "stripped_warped_stem", new BlockNetherStem(MapColor.CYAN));
            CRIMSON_HYPHAE = register(registry, "crimson_hyphae", new BlockNetherStem(MapColor.RED));
            WARPED_HYPHAE = register(registry, "warped_hyphae", new BlockNetherStem(MapColor.PURPLE));
            STRIPPED_CRIMSON_HYPHAE = register(registry, "stripped_crimson_hyphae", new BlockNetherStem(MapColor.RED));
            STRIPPED_WARPED_HYPHAE = register(registry, "stripped_warped_hyphae", new BlockNetherStem(MapColor.PURPLE));
            WARPED_WART_BLOCK = register(registry, "warped_wart_block", new BlockSimple(Material.GRASS, MapColor.CYAN, PortiumSoundTypes.WART).setHardness(1.0F));
            SHROOMLIGHT = register(registry, "shroomlight", new BlockSimple(Material.GRASS, MapColor.RED, PortiumSoundTypes.SHROOMLIGHT).setHardness(1.0F));
            SHROOMLIGHT.setLightLevel(1.0F);
            CRIMSON_FUNGUS = register(registry, "crimson_fungus", new BlockNetherFungus(MapColor.NETHERRACK, false));
            WARPED_FUNGUS = register(registry, "warped_fungus", new BlockNetherFungus(MapColor.CYAN, true));
            CRIMSON_ROOTS = register(registry, "crimson_roots", new BlockNetherRoots(MapColor.NETHERRACK, false));
            WARPED_ROOTS = register(registry, "warped_roots", new BlockNetherRoots(MapColor.CYAN, false));
            NETHER_SPROUTS = register(registry, "nether_sprouts", new BlockNetherRoots(MapColor.CYAN, true));
            BlockNetherVine weeping = new BlockNetherVine(MapColor.NETHERRACK, EnumFacing.DOWN);
            WEEPING_VINES = register(registry, "weeping_vines", weeping);
            WEEPING_VINES_PLANT = registerNoItem(registry, "weeping_vines_plant", new BlockNetherVinePlant(MapColor.NETHERRACK, weeping));
            BlockNetherVine twisting = new BlockNetherVine(MapColor.CYAN, EnumFacing.UP);
            TWISTING_VINES = register(registry, "twisting_vines", twisting);
            TWISTING_VINES_PLANT = registerNoItem(registry, "twisting_vines_plant", new BlockNetherVinePlant(MapColor.CYAN, twisting));
        }
        if (enabled.soulSoil) {
            Block soil = new BlockSimple(Material.GROUND, MapColor.BROWN, PortiumSoundTypes.SOUL_SOIL).setHardness(0.5F);
            soil.setHarvestLevel("shovel", 0);
            SOUL_SOIL = register(registry, "soul_soil", soil);
            SOUL_FIRE = registerNoItem(registry, "soul_fire", new BlockSoulFire());
        }
        if (enabled.basalt) {
            BASALT = register(registry, "basalt", new BlockBasalt());
            POLISHED_BASALT = register(registry, "polished_basalt", new BlockBasalt());
        }
        if (enabled.blackstone) {
            Block blackstone = new BlockSimple(Material.ROCK, MapColor.BLACK, SoundType.STONE).setHardness(1.5F).setResistance(10.0F);
            blackstone.setHarvestLevel("pickaxe", 0);
            BLACKSTONE = register(registry, "blackstone", blackstone);
            GILDED_BLACKSTONE = register(registry, "gilded_blackstone", BlockNetherNuggetOre.gildedBlackstone(PortiumSoundTypes.GILDED_BLACKSTONE));
        }
        if (enabled.netherGoldOre) NETHER_GOLD_ORE = register(registry, "nether_gold_ore", BlockNetherNuggetOre.goldOre(PortiumSoundTypes.NETHER_GOLD));
        if (enabled.ancientDebris) {
            Block debris = new BlockSimple(Material.IRON, MapColor.BLACK, PortiumSoundTypes.ANCIENT_DEBRIS).setHardness(30.0F).setResistance(2000.0F);
            debris.setHarvestLevel("pickaxe", 3);
            ANCIENT_DEBRIS = register(registry, "ancient_debris", debris, com.michaelsebero.portium.item.ItemBlockFireproof::new);
        }
        if (enabled.ancientDebris && PortiumConfig.items.netherite) {
            NETHERITE_BLOCK = register(registry, "netherite_block", new com.michaelsebero.portium.block.nether.BlockNetherite(),
                    com.michaelsebero.portium.item.ItemBlockFireproof::new);
            SMITHING_TABLE = register(registry, "smithing_table", new com.michaelsebero.portium.block.BlockSmithingTable());
        }
        if (enabled.cryingObsidian) CRYING_OBSIDIAN = register(registry, "crying_obsidian", new BlockCryingObsidian());
        if (enabled.netherForests && enabled.netherWoods) {
            registerNetherWood(registry, "crimson", MapColor.MAGENTA);
            registerNetherWood(registry, "warped", MapColor.CYAN);
        }
        if (enabled.blackstone && enabled.blackstoneFamily) registerBlackstoneFamily(registry);
        registerCaves117(registry, enabled);
        registerWild119(registry, enabled);
        Content120.registerBlocks(registry, enabled);
        if (enabled.netherBricks116) {
            CRACKED_NETHER_BRICKS = register(registry, "cracked_nether_bricks", stone(MapColor.NETHERRACK, 2.0F, 6.0F));
            register(registry, "chiseled_nether_bricks", stone(MapColor.NETHERRACK, 2.0F, 6.0F));
            register(registry, "quartz_bricks", stone(MapColor.QUARTZ, 0.8F, 0.8F));
        }
    }

    public static Block LANTERN;
    public static Block SOUL_LANTERN;
    public static Block CHAIN;
    public static Block SOUL_TORCH;
    public static Block CAMPFIRE;
    public static Block SOUL_CAMPFIRE;
    public static Block TARGET;
    public static Block CORNFLOWER;
    public static Block LILY_OF_THE_VALLEY;
    public static Block WITHER_ROSE;
    public static Block SWEET_BERRY_BUSH;
    public static Block BAMBOO;
    public static Block BAMBOO_SAPLING;
    public static Block BARREL;
    public static Block SMOKER;
    public static Block BLAST_FURNACE;
    public static Block COMPOSTER;
    public static Block FLETCHING_TABLE;
    public static Block GRINDSTONE;
    public static Block STONECUTTER;
    public static Block LOOM;
    public static Block CARTOGRAPHY_TABLE;
    public static Block BELL;
    public static Block LECTERN;
    public static Block JIGSAW;
    public static Block SCAFFOLDING;
    public static Block HONEY_BLOCK;
    public static Block BEE_NEST;
    public static Block BEEHIVE;
    public static Block HONEYCOMB_BLOCK;
    public static Block LODESTONE;
    public static Block RESPAWN_ANCHOR;

    /** Lanterns, chains, soul torches and campfires (1.14, 1.16); target blocks, lodestones and respawn anchors (1.16). */
    private static void registerLights(IForgeRegistry<Block> registry, PortiumConfig.Blocks enabled) {
        if (enabled.soulTorches) SOUL_TORCH = register(registry, "soul_torch", new com.michaelsebero.portium.block.light.BlockSoulTorch());
        if (enabled.lanterns) {
            LANTERN = register(registry, "lantern", new com.michaelsebero.portium.block.light.BlockLantern(15));
            SOUL_LANTERN = register(registry, "soul_lantern", new com.michaelsebero.portium.block.light.BlockLantern(10));
        }
        if (enabled.chains) CHAIN = register(registry, "chain", new com.michaelsebero.portium.block.light.BlockChain());
        if (enabled.campfires) {
            CAMPFIRE = register(registry, "campfire", new com.michaelsebero.portium.block.light.BlockCampfire(true, 1, 15));
            SOUL_CAMPFIRE = register(registry, "soul_campfire", new com.michaelsebero.portium.block.light.BlockCampfire(false, 2, 10));
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityCampfire.class, new ResourceLocation(Tags.MOD_ID, "campfire"));
        }
        if (enabled.target) TARGET = register(registry, "target", new com.michaelsebero.portium.block.BlockTarget());
        if (enabled.lodestone) {
            Block lodestone = new BlockSimple(Material.ANVIL, MapColor.IRON, PortiumSoundTypes.LODESTONE).setHardness(3.5F);
            lodestone.setHarvestLevel("pickaxe", 0);
            LODESTONE = register(registry, "lodestone", lodestone);
        }
        if (enabled.respawnAnchor) RESPAWN_ANCHOR = register(registry, "respawn_anchor", new com.michaelsebero.portium.block.nether.BlockRespawnAnchor());
    }

    /** 1.14's job blocks: barrel, smoker, blast furnace, composter, fletching table. */
    private static void registerWorkstations(IForgeRegistry<Block> registry, PortiumConfig.Blocks enabled) {
        if (enabled.barrel) {
            BARREL = register(registry, "barrel", new com.michaelsebero.portium.block.workstation.BlockBarrel());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityBarrel.class, new ResourceLocation(Tags.MOD_ID, "barrel"));
        }
        if (enabled.smokerAndBlastFurnace) {
            SMOKER = register(registry, "smoker", new com.michaelsebero.portium.block.workstation.BlockCookingFurnace(
                    com.michaelsebero.portium.recipe.CookingRecipes.Type.SMOKING, com.michaelsebero.portium.inventory.PortiumGuis.SMOKER, PortiumStats.INTERACT_WITH_SMOKER));
            BLAST_FURNACE = register(registry, "blast_furnace", new com.michaelsebero.portium.block.workstation.BlockCookingFurnace(
                    com.michaelsebero.portium.recipe.CookingRecipes.Type.BLASTING, com.michaelsebero.portium.inventory.PortiumGuis.BLAST_FURNACE,
                    PortiumStats.INTERACT_WITH_BLAST_FURNACE));
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityCookingFurnace.Smoker.class, new ResourceLocation(Tags.MOD_ID, "smoker"));
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityCookingFurnace.BlastFurnace.class, new ResourceLocation(Tags.MOD_ID, "blast_furnace"));
        }
        if (enabled.composter) {
            COMPOSTER = register(registry, "composter", new com.michaelsebero.portium.block.workstation.BlockComposter());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityComposter.class, new ResourceLocation(Tags.MOD_ID, "composter"));
        }
        if (enabled.fletchingTable) {
            Block table = new BlockSimple(Material.WOOD, MapColor.WOOD, SoundType.WOOD).setHardness(2.5F).setCreativeTab(net.minecraft.creativetab.CreativeTabs.DECORATIONS);
            table.setHarvestLevel("axe", 0);
            FLETCHING_TABLE = register(registry, "fletching_table", table);
        }
        if (enabled.grindstone) GRINDSTONE = register(registry, "grindstone", new com.michaelsebero.portium.block.workstation.BlockGrindstone());
        if (enabled.stonecutter) STONECUTTER = register(registry, "stonecutter", new com.michaelsebero.portium.block.workstation.BlockStonecutter());
        if (enabled.loom) {
            com.michaelsebero.portium.item.BannerPatterns116.register();
            LOOM = register(registry, "loom", new com.michaelsebero.portium.block.workstation.BlockLoom());
        }
        if (enabled.cartographyTable) {
            CARTOGRAPHY_TABLE = register(registry, "cartography_table", new com.michaelsebero.portium.block.workstation.BlockCartographyTable());
        }
        if (enabled.bell) {
            BELL = register(registry, "bell", new com.michaelsebero.portium.block.village.BlockBell());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityBell.class, new ResourceLocation(Tags.MOD_ID, "bell"));
        }
        // The jigsaw block (1.14): for operators, so in no creative tab, as in 1.16.
        JIGSAW = register(registry, "jigsaw", new com.michaelsebero.portium.block.jigsaw.BlockJigsaw());
        GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityJigsaw.class, new ResourceLocation(Tags.MOD_ID, "jigsaw"));
        if (enabled.lectern) {
            LECTERN = register(registry, "lectern", new com.michaelsebero.portium.block.village.BlockLectern());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityLectern.class, new ResourceLocation(Tags.MOD_ID, "lectern"));
        }
        if (enabled.honey) {
            HONEY_BLOCK = register(registry, "honey_block", new com.michaelsebero.portium.block.bee.BlockHoney());
            Block honeycomb = new BlockSimple(Material.CLAY, MapColor.ADOBE, com.michaelsebero.portium.init.PortiumSoundTypes.CORAL).setHardness(0.6F)
                    .setCreativeTab(net.minecraft.creativetab.CreativeTabs.DECORATIONS);
            HONEYCOMB_BLOCK = register(registry, "honeycomb_block", honeycomb);
        }
        if (enabled.beehives) {
            BEE_NEST = register(registry, "bee_nest", new com.michaelsebero.portium.block.bee.BlockBeehive(true), com.michaelsebero.portium.item.ItemBeehive::new);
            BEEHIVE = register(registry, "beehive", new com.michaelsebero.portium.block.bee.BlockBeehive(false), com.michaelsebero.portium.item.ItemBeehive::new);
            GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityBeehive.class, new ResourceLocation(Tags.MOD_ID, "beehive"));
        }
        if (enabled.scaffolding) {
            SCAFFOLDING = register(registry, "scaffolding", new com.michaelsebero.portium.block.BlockScaffolding(),
                    com.michaelsebero.portium.item.ItemScaffolding::new);
        }
    }

    /** 1.14's flowers, sweet berry bushes and bamboo, and flower pots of Portium's plants (1.13 gives each its block). */
    private static void registerPlants(IForgeRegistry<Block> registry, PortiumConfig.Blocks enabled) {
        if (enabled.flowers114) {
            CORNFLOWER = register(registry, "cornflower", new com.michaelsebero.portium.block.plant.BlockPortiumFlower(net.minecraft.init.MobEffects.JUMP_BOOST, 6));
            LILY_OF_THE_VALLEY = register(registry, "lily_of_the_valley",
                    new com.michaelsebero.portium.block.plant.BlockPortiumFlower(net.minecraft.init.MobEffects.POISON, 12));
            WITHER_ROSE = register(registry, "wither_rose", new com.michaelsebero.portium.block.plant.BlockWitherRose());
        }
        if (enabled.sweetBerries) SWEET_BERRY_BUSH = registerNoItem(registry, "sweet_berry_bush", new com.michaelsebero.portium.block.plant.BlockSweetBerryBush());
        if (enabled.bamboo) {
            BAMBOO = register(registry, "bamboo", new com.michaelsebero.portium.block.plant.BlockBamboo());
            BAMBOO_SAPLING = registerNoItem(registry, "bamboo_sapling", new com.michaelsebero.portium.block.plant.BlockBambooSapling());
        }
        for (Block plant : new Block[] {CORNFLOWER, LILY_OF_THE_VALLEY, WITHER_ROSE, BAMBOO, CRIMSON_FUNGUS, WARPED_FUNGUS, CRIMSON_ROOTS, WARPED_ROOTS}) {
            if (plant == null) continue;
            com.michaelsebero.portium.block.plant.BlockPortiumFlowerPot pot = new com.michaelsebero.portium.block.plant.BlockPortiumFlowerPot(plant);
            registerNoItem(registry, "potted_" + plant.getRegistryName().getPath(), pot);
            com.michaelsebero.portium.block.plant.FlowerPots.register(plant, pot);
        }
    }

    public static Block DEEPSLATE;
    public static Block COBBLED_DEEPSLATE;
    public static Block POLISHED_DEEPSLATE;
    public static Block DEEPSLATE_BRICKS;
    public static Block DEEPSLATE_TILES;
    public static Block CRACKED_DEEPSLATE_BRICKS;
    public static Block CRACKED_DEEPSLATE_TILES;
    public static Block TUFF;
    public static Block CALCITE;
    public static Block SMOOTH_BASALT;
    public static Block COPPER_ORE;
    public static Block AMETHYST_BLOCK;
    public static Block BUDDING_AMETHYST;
    /** Small bud, medium bud, large bud, cluster (1.17). */
    public static Block[] AMETHYST_STAGES;
    /** 1.17's ores by name (copper_ore, deepslate_iron_ore...), for smelting and ore names. */
    public static final Map<String, Block> ORES_117 = new LinkedHashMap<>();
    /** The copper blocks, stairs and slabs by name, for recipes. */
    public static final Map<String, Block> COPPER = new LinkedHashMap<>();

    /** 1.17's deepslate, tuff, calcite, smooth basalt, ores, raw ore blocks, copper and amethyst. */
    private static void registerCaves117(IForgeRegistry<Block> registry, PortiumConfig.Blocks enabled) {
        if (enabled.deepslate) {
            DEEPSLATE = register(registry, "deepslate", new com.michaelsebero.portium.block.caves.BlockDeepslate(() -> COBBLED_DEEPSLATE));
            COBBLED_DEEPSLATE = register(registry, "cobbled_deepslate", deepslate(PortiumSoundTypes.DEEPSLATE));
            stoneFamily(registry, "cobbled_deepslate", COBBLED_DEEPSLATE.getDefaultState(), MapColor.BLACK, 3.5F, 6.0F, true, true, true);
            POLISHED_DEEPSLATE = register(registry, "polished_deepslate", deepslate(PortiumSoundTypes.POLISHED_DEEPSLATE));
            stoneFamily(registry, "polished_deepslate", POLISHED_DEEPSLATE.getDefaultState(), MapColor.BLACK, 3.5F, 6.0F, true, true, true);
            DEEPSLATE_BRICKS = register(registry, "deepslate_bricks", deepslate(PortiumSoundTypes.DEEPSLATE_BRICKS));
            stoneFamily(registry, "deepslate_brick", DEEPSLATE_BRICKS.getDefaultState(), MapColor.BLACK, 3.5F, 6.0F, true, true, true);
            CRACKED_DEEPSLATE_BRICKS = register(registry, "cracked_deepslate_bricks", deepslate(PortiumSoundTypes.DEEPSLATE_BRICKS));
            DEEPSLATE_TILES = register(registry, "deepslate_tiles", deepslate(PortiumSoundTypes.DEEPSLATE_TILES));
            stoneFamily(registry, "deepslate_tile", DEEPSLATE_TILES.getDefaultState(), MapColor.BLACK, 3.5F, 6.0F, true, true, true);
            CRACKED_DEEPSLATE_TILES = register(registry, "cracked_deepslate_tiles", deepslate(PortiumSoundTypes.DEEPSLATE_TILES));
            register(registry, "chiseled_deepslate", deepslate(PortiumSoundTypes.DEEPSLATE_BRICKS));
            TUFF = register(registry, "tuff", new BlockSimple(Material.ROCK, MapColor.GRAY_STAINED_HARDENED_CLAY, PortiumSoundTypes.TUFF)
                    .setHardness(1.5F).setResistance(6.0F * 5.0F / 3.0F));
            TUFF.setHarvestLevel("pickaxe", 0);
            CALCITE = register(registry, "calcite", new BlockSimple(Material.ROCK, MapColor.WHITE_STAINED_HARDENED_CLAY, PortiumSoundTypes.CALCITE)
                    .setHardness(0.75F).setResistance(0.75F * 5.0F / 3.0F));
            CALCITE.setHarvestLevel("pickaxe", 0);
            if (BASALT != null) {
                SMOOTH_BASALT = register(registry, "smooth_basalt", new BlockSimple(Material.ROCK, MapColor.BLACK, PortiumSoundTypes.BASALT)
                        .setHardness(1.25F).setResistance(4.2F * 5.0F / 3.0F));
                SMOOTH_BASALT.setHarvestLevel("pickaxe", 0);
            }
            ore(registry, "deepslate_coal_ore", 0, () -> new net.minecraft.item.ItemStack(net.minecraft.init.Items.COAL), 1, 1, 0, 2);
            ore(registry, "deepslate_iron_ore", 1, () -> stack(PortiumItems.RAW_IRON), 1, 1, 0, 0);
            ore(registry, "deepslate_gold_ore", 2, () -> stack(PortiumItems.RAW_GOLD), 1, 1, 0, 0);
            ORES_117.put("deepslate_redstone_ore", register(registry, "deepslate_redstone_ore", new com.michaelsebero.portium.block.caves.BlockDeepslateRedstoneOre()));
            ore(registry, "deepslate_emerald_ore", 2, () -> new net.minecraft.item.ItemStack(net.minecraft.init.Items.EMERALD), 1, 1, 3, 7);
            ore(registry, "deepslate_lapis_ore", 1, () -> new net.minecraft.item.ItemStack(net.minecraft.init.Items.DYE, 1, 4), 4, 9, 2, 5);
            ore(registry, "deepslate_diamond_ore", 2, () -> new net.minecraft.item.ItemStack(net.minecraft.init.Items.DIAMOND), 1, 1, 3, 7);
            register(registry, "raw_iron_block", rawBlock(MapColor.ADOBE));
            register(registry, "raw_gold_block", rawBlock(MapColor.GOLD));
        }
        if (enabled.copper) {
            COPPER_ORE = register(registry, "copper_ore", new com.michaelsebero.portium.block.caves.BlockModernOre(MapColor.STONE, SoundType.STONE, 3.0F, 3.0F, 1,
                    () -> stack(PortiumItems.RAW_COPPER), 2, 5, 0, 0, false));
            ORES_117.put("copper_ore", COPPER_ORE);
            if (enabled.deepslate) ore(registry, "deepslate_copper_ore", 1, () -> stack(PortiumItems.RAW_COPPER), 2, 5, 0, 0);
            register(registry, "raw_copper_block", rawBlock(MapColor.ADOBE));
            registerCopper(registry);
        }
        if (enabled.lushCaves) registerLushCaves(registry);
        registerCaveBlocks117(registry, enabled);
        if (enabled.amethyst) {
            AMETHYST_BLOCK = register(registry, "amethyst_block", new com.michaelsebero.portium.block.caves.BlockAmethyst());
            BUDDING_AMETHYST = register(registry, "budding_amethyst", new com.michaelsebero.portium.block.caves.BlockBuddingAmethyst(() -> AMETHYST_STAGES));
            java.util.function.Supplier<Item> shard = () -> PortiumItems.AMETHYST_SHARD;
            AMETHYST_STAGES = new Block[] {
                    register(registry, "small_amethyst_bud", new com.michaelsebero.portium.block.caves.BlockAmethystCluster(3, 4, 1,
                            PortiumSoundTypes.SMALL_AMETHYST_BUD, false, shard)),
                    register(registry, "medium_amethyst_bud", new com.michaelsebero.portium.block.caves.BlockAmethystCluster(4, 3, 2,
                            PortiumSoundTypes.MEDIUM_AMETHYST_BUD, false, shard)),
                    register(registry, "large_amethyst_bud", new com.michaelsebero.portium.block.caves.BlockAmethystCluster(5, 3, 4,
                            PortiumSoundTypes.LARGE_AMETHYST_BUD, false, shard)),
                    register(registry, "amethyst_cluster", new com.michaelsebero.portium.block.caves.BlockAmethystCluster(7, 3, 5,
                            PortiumSoundTypes.AMETHYST_CLUSTER, true, shard))};
            register(registry, "tinted_glass", new com.michaelsebero.portium.block.caves.BlockTintedGlass());
        }
    }

    public static Block MOSS_BLOCK;
    public static Block MOSS_CARPET;
    public static Block AZALEA;
    public static Block FLOWERING_AZALEA;
    public static Block AZALEA_LEAVES;
    public static Block FLOWERING_AZALEA_LEAVES;
    public static Block ROOTED_DIRT;
    public static Block HANGING_ROOTS;
    public static Block SPORE_BLOSSOM;
    public static Block CAVE_VINES;
    public static Block CAVE_VINES_PLANT;
    public static Block BIG_DRIPLEAF;
    public static Block BIG_DRIPLEAF_STEM;
    public static Block SMALL_DRIPLEAF;
    public static Block GLOW_LICHEN;

    // 1.19 and 1.20 (registerWild119)
    public static Block MUD;
    public static Block PACKED_MUD;
    public static Block MUD_BRICKS;
    public static Block MANGROVE_ROOTS;
    public static Block MUDDY_MANGROVE_ROOTS;
    public static Block REINFORCED_DEEPSLATE;
    public static Block MANGROVE_LEAVES;
    public static Block CHERRY_LEAVES;
    public static Block MANGROVE_PROPAGULE;
    public static Block CHERRY_SAPLING;
    public static Block PINK_PETALS;
    public static Block FROGSPAWN;
    /** The modern woods' blocks by name (mangrove_log, cherry_planks, bamboo_mosaic...). */
    public static final java.util.Map<String, Block> WOODS_120 = new java.util.LinkedHashMap<>();
    /** Log → stripped log, wood → stripped wood, for the axe. */
    public static final java.util.Map<Block, Block> STRIPPED_120 = new java.util.HashMap<>();
    public static Block POWDER_SNOW;

    public static Block POINTED_DRIPSTONE;
    public static Block DRIPSTONE_BLOCK;
    public static Block LIGHTNING_ROD;
    public static Block SCULK_SENSOR;
    public static Block SCULK;
    public static Block SCULK_VEIN;
    public static Block SCULK_CATALYST;
    public static Block SCULK_SHRIEKER;
    /** Plain, then the 16 colours in dye order. */
    public static final java.util.List<Block> CANDLES = new java.util.ArrayList<>();
    public static final java.util.List<Block> CANDLE_CAKES = new java.util.ArrayList<>();

    /** 1.17's dripstone, powder snow, candles and lightning rod. */
    private static void registerCaveBlocks117(IForgeRegistry<Block> registry, PortiumConfig.Blocks enabled) {
        if (enabled.dripstone) {
            DRIPSTONE_BLOCK = register(registry, "dripstone_block", new Block(Material.ROCK, MapColor.BROWN_STAINED_HARDENED_CLAY) {
                {
                    this.setHardness(1.5F).setResistance(1.0F * 5.0F / 3.0F);
                    this.setSoundType(PortiumSoundTypes.DRIPSTONE_BLOCK);
                    this.setHarvestLevel("pickaxe", 0);
                    this.setCreativeTab(net.minecraft.creativetab.CreativeTabs.BUILDING_BLOCKS);
                }
            });
            POINTED_DRIPSTONE = register(registry, "pointed_dripstone", new com.michaelsebero.portium.block.caves.BlockPointedDripstone());
        }
        if (enabled.powderSnow) POWDER_SNOW = registerNoItem(registry, "powder_snow", new com.michaelsebero.portium.block.caves.BlockPowderSnow());
        if (enabled.candles) {
            com.michaelsebero.portium.block.candle.BlockCandle plain = new com.michaelsebero.portium.block.candle.BlockCandle(null);
            CANDLES.add(register(registry, "candle", plain, com.michaelsebero.portium.item.ItemCandle::new));
            CANDLE_CAKES.add(registerNoItem(registry, "candle_cake", new com.michaelsebero.portium.block.candle.BlockCandleCake(plain)));
            for (net.minecraft.item.EnumDyeColor color : net.minecraft.item.EnumDyeColor.values()) {
                String name = com.michaelsebero.portium.block.candle.BlockCandle.colorName(color);
                com.michaelsebero.portium.block.candle.BlockCandle candle = new com.michaelsebero.portium.block.candle.BlockCandle(color);
                CANDLES.add(register(registry, name + "_candle", candle, com.michaelsebero.portium.item.ItemCandle::new));
                CANDLE_CAKES.add(registerNoItem(registry, name + "_candle_cake", new com.michaelsebero.portium.block.candle.BlockCandleCake(candle)));
            }
        }
        if (enabled.sculkSensor) {
            SCULK_SENSOR = register(registry, "sculk_sensor", new com.michaelsebero.portium.block.sculk.BlockSculkSensor());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.block.sculk.TileEntitySculkSensor.class, new ResourceLocation(Tags.MOD_ID, "sculk_sensor"));
        }
        if (enabled.sculk) {
            SCULK = register(registry, "sculk", new com.michaelsebero.portium.block.sculk.BlockSculk());
            SCULK_VEIN = register(registry, "sculk_vein", new com.michaelsebero.portium.block.sculk.BlockSculkVein(0), com.michaelsebero.portium.item.ItemSculkVein::new);
            registerNoItem(registry, "sculk_vein_up", new com.michaelsebero.portium.block.sculk.BlockSculkVein(1));
            registerNoItem(registry, "sculk_vein_down", new com.michaelsebero.portium.block.sculk.BlockSculkVein(2));
            registerNoItem(registry, "sculk_vein_up_down", new com.michaelsebero.portium.block.sculk.BlockSculkVein(3));
            SCULK_CATALYST = register(registry, "sculk_catalyst", new com.michaelsebero.portium.block.sculk.BlockSculkCatalyst());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.block.sculk.TileEntitySculkCatalyst.class, new ResourceLocation(Tags.MOD_ID, "sculk_catalyst"));
            SCULK_SHRIEKER = register(registry, "sculk_shrieker", new com.michaelsebero.portium.block.sculk.BlockSculkShrieker());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.block.sculk.TileEntitySculkShrieker.class, new ResourceLocation(Tags.MOD_ID, "sculk_shrieker"));
        }
        if (enabled.lightningRod && !COPPER.isEmpty()) {
            LIGHTNING_ROD = register(registry, "lightning_rod", new com.michaelsebero.portium.block.caves.BlockLightningRod());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.block.caves.BlockLightningRod.TileEntityLightningRod.class,
                    new ResourceLocation(Tags.MOD_ID, "lightning_rod"));
        }
    }

    /** 1.17's lush cave plants. */
    private static void registerLushCaves(IForgeRegistry<Block> registry) {
        MOSS_BLOCK = register(registry, "moss_block", new com.michaelsebero.portium.block.caves.BlockMoss());
        MOSS_CARPET = register(registry, "moss_carpet", new com.michaelsebero.portium.block.caves.BlockMossCarpet());
        AZALEA = register(registry, "azalea", new com.michaelsebero.portium.block.caves.BlockAzalea(PortiumSoundTypes.AZALEA));
        FLOWERING_AZALEA = register(registry, "flowering_azalea", new com.michaelsebero.portium.block.caves.BlockAzalea(PortiumSoundTypes.FLOWERING_AZALEA));
        AZALEA_LEAVES = register(registry, "azalea_leaves", new com.michaelsebero.portium.block.caves.BlockAzaleaLeaves(() -> AZALEA));
        FLOWERING_AZALEA_LEAVES = register(registry, "flowering_azalea_leaves", new com.michaelsebero.portium.block.caves.BlockAzaleaLeaves(() -> FLOWERING_AZALEA));
        ROOTED_DIRT = register(registry, "rooted_dirt", new com.michaelsebero.portium.block.caves.BlockRootedDirt());
        HANGING_ROOTS = register(registry, "hanging_roots", new com.michaelsebero.portium.block.caves.BlockHangingRoots());
        SPORE_BLOSSOM = register(registry, "spore_blossom", new com.michaelsebero.portium.block.caves.BlockSporeBlossom());
        CAVE_VINES = registerNoItem(registry, "cave_vines", new com.michaelsebero.portium.block.caves.BlockCaveVines(true));
        CAVE_VINES_PLANT = registerNoItem(registry, "cave_vines_plant", new com.michaelsebero.portium.block.caves.BlockCaveVines(false));
        BIG_DRIPLEAF = register(registry, "big_dripleaf", new com.michaelsebero.portium.block.caves.BlockBigDripleaf());
        BIG_DRIPLEAF_STEM = registerNoItem(registry, "big_dripleaf_stem", new com.michaelsebero.portium.block.caves.BlockBigDripleafStem());
        SMALL_DRIPLEAF = register(registry, "small_dripleaf", new com.michaelsebero.portium.block.caves.BlockSmallDripleaf(),
                block -> new com.michaelsebero.portium.item.ItemSmallDripleaf(block));
        GLOW_LICHEN = register(registry, "glow_lichen", new com.michaelsebero.portium.block.caves.BlockGlowLichen(0),
                com.michaelsebero.portium.item.ItemGlowLichen::new);
        registerNoItem(registry, "glow_lichen_up", new com.michaelsebero.portium.block.caves.BlockGlowLichen(1));
        registerNoItem(registry, "glow_lichen_down", new com.michaelsebero.portium.block.caves.BlockGlowLichen(2));
        registerNoItem(registry, "glow_lichen_up_down", new com.michaelsebero.portium.block.caves.BlockGlowLichen(3));
    }

    private static net.minecraft.item.ItemStack stack(@javax.annotation.Nullable Item item) {
        return item == null ? net.minecraft.item.ItemStack.EMPTY : new net.minecraft.item.ItemStack(item);
    }

    /** Cobbled deepslate and the blocks made from it: 3.5 hard, 6 blast resistance (1.17). */
    private static Block deepslate(SoundType sound) {
        Block block = new BlockSimple(Material.ROCK, MapColor.BLACK, sound).setHardness(3.5F).setResistance(6.0F * 5.0F / 3.0F);
        block.setHarvestLevel("pickaxe", 0);
        return block;
    }

    /** A deepslate ore (1.17): 4.5 hard, 3 blast resistance. */
    private static void ore(IForgeRegistry<Block> registry, String name, int harvestLevel, java.util.function.Supplier<net.minecraft.item.ItemStack> drop,
                            int min, int max, int minXp, int maxXp) {
        ORES_117.put(name, register(registry, name, new com.michaelsebero.portium.block.caves.BlockModernOre(MapColor.BLACK, PortiumSoundTypes.DEEPSLATE,
                4.5F, 3.0F, harvestLevel, drop, min, max, minXp, maxXp, false)));
    }

    private static Block rawBlock(MapColor mapColor) {
        Block block = new BlockSimple(Material.ROCK, mapColor, SoundType.STONE).setHardness(5.0F).setResistance(6.0F * 5.0F / 3.0F);
        block.setHarvestLevel("pickaxe", 1);
        return block;
    }

    /**
     * Copper's 32 blocks (1.17): block, cut copper, cut stairs and cut slab, at each of four stages, unwaxed and waxed;
     * each unwaxed one ages into the next stage, and each is waxed into its waxed twin.
     */
    private static void registerCopper(IForgeRegistry<Block> registry) {
        com.michaelsebero.portium.block.caves.Copper.Age[] ages = com.michaelsebero.portium.block.caves.Copper.Age.values();
        String[] prefixes = {"", "exposed_", "weathered_", "oxidized_"};
        Block[][] previous = null;
        Block[][] unwaxed = null;
        for (boolean waxed : new boolean[] {false, true}) {
            String w = waxed ? "waxed_" : "";
            for (int i = 0; i < ages.length; i++) {
                String full = w + (i == 0 ? "copper_block" : prefixes[i] + "copper");
                String cut = w + prefixes[i] + "cut_copper";
                com.michaelsebero.portium.block.caves.BlockCopper block = register(registry, full, new com.michaelsebero.portium.block.caves.BlockCopper(ages[i], waxed));
                com.michaelsebero.portium.block.caves.BlockCopper cutBlock = register(registry, cut, new com.michaelsebero.portium.block.caves.BlockCopper(ages[i], waxed));
                Block stairs = register(registry, cut + "_stairs", new com.michaelsebero.portium.block.caves.BlockCopperStairs(cutBlock));
                com.michaelsebero.portium.block.caves.BlockCopperSlab.Half half = new com.michaelsebero.portium.block.caves.BlockCopperSlab.Half(ages[i], waxed);
                com.michaelsebero.portium.block.caves.BlockCopperSlab.Double doubleSlab = new com.michaelsebero.portium.block.caves.BlockCopperSlab.Double(ages[i], waxed, half);
                register(registry, cut + "_slab", half, b -> new ItemSlab(b, half, doubleSlab));
                registerNoItem(registry, cut + "_slab_double", doubleSlab);
                COPPER.put(full, block);
                COPPER.put(cut, cutBlock);
                COPPER.put(cut + "_stairs", stairs);
                COPPER.put(cut + "_slab", half);
                Block[] set = {block, cutBlock, stairs, half, doubleSlab};
                if (!waxed) {
                    if (previous != null && i > 0) {
                        for (int k = 0; k < set.length; k++) com.michaelsebero.portium.block.caves.Copper.ages(unwaxed[i - 1][k], set[k]);
                    }
                    if (unwaxed == null) unwaxed = new Block[ages.length][];
                    unwaxed[i] = set;
                    previous = unwaxed;
                } else {
                    for (int k = 0; k < set.length; k++) com.michaelsebero.portium.block.caves.Copper.waxes(unwaxed[i][k], set[k]);
                }
            }
        }
    }

    public static Block CRACKED_NETHER_BRICKS;
    public static Block POLISHED_BLACKSTONE;
    public static Block POLISHED_BLACKSTONE_BRICKS;
    public static Block CRACKED_POLISHED_BLACKSTONE_BRICKS;

    /** A plain block of a stone: pickaxe needed, hardness and blast resistance as 1.16 gives them. */
    private static Block stone(MapColor mapColor, float hardness, float resistance116) {
        Block block = new BlockSimple(Material.ROCK, mapColor, SoundType.STONE).setHardness(hardness).setResistance(resistance116 * 5.0F / 3.0F);
        block.setHarvestLevel("pickaxe", 0);
        return block;
    }

    /** 1.16's blackstone family: polished blackstone, its bricks, and their stairs, slabs, walls, button and plate. */
    private static void registerBlackstoneFamily(IForgeRegistry<Block> registry) {
        stoneFamily(registry, "blackstone", BLACKSTONE.getDefaultState(), MapColor.BLACK, 2.0F, 6.0F, true, true, true);
        POLISHED_BLACKSTONE = register(registry, "polished_blackstone", stone(MapColor.BLACK, 2.0F, 6.0F));
        stoneFamily(registry, "polished_blackstone", POLISHED_BLACKSTONE.getDefaultState(), MapColor.BLACK, 2.0F, 6.0F, true, true, true);
        register(registry, "polished_blackstone_button", new com.michaelsebero.portium.block.building.BlockStoneButton());
        register(registry, "polished_blackstone_pressure_plate", new com.michaelsebero.portium.block.building.BlockStonePressurePlate(MapColor.BLACK));
        POLISHED_BLACKSTONE_BRICKS = register(registry, "polished_blackstone_bricks", stone(MapColor.BLACK, 1.5F, 6.0F));
        CRACKED_POLISHED_BLACKSTONE_BRICKS = register(registry, "cracked_polished_blackstone_bricks", stone(MapColor.BLACK, 1.5F, 6.0F));
        register(registry, "chiseled_polished_blackstone", stone(MapColor.BLACK, 1.5F, 6.0F));
        stoneFamily(registry, "polished_blackstone_brick", POLISHED_BLACKSTONE_BRICKS.getDefaultState(), MapColor.BLACK, 2.0F, 6.0F, true, true, true);
    }

    /** 1.14's stairs, slabs and walls of the stones 1.12 has (and Portium's smooth ones). */
    private static void registerStoneVariants(IForgeRegistry<Block> registry) {
        net.minecraft.block.state.IBlockState stone = Blocks.STONE.getDefaultState();
        stoneFamily(registry, "stone", stone, MapColor.STONE, 2.0F, 6.0F, true, true, false);
        String[] stones = {"granite", "polished_granite", "diorite", "polished_diorite", "andesite", "polished_andesite"};
        MapColor[] colors = {MapColor.DIRT, MapColor.DIRT, MapColor.QUARTZ, MapColor.QUARTZ, MapColor.STONE, MapColor.STONE};
        for (int i = 0; i < stones.length; i++) {
            boolean polished = stones[i].startsWith("polished");
            stoneFamily(registry, stones[i], Blocks.STONE.getStateFromMeta(i + 1), colors[i], 1.5F, 6.0F, true, true, !polished);
        }
        stoneFamily(registry, "mossy_cobblestone", Blocks.MOSSY_COBBLESTONE.getDefaultState(), MapColor.STONE, 2.0F, 6.0F, true, true, false);
        stoneFamily(registry, "mossy_stone_brick", Blocks.STONEBRICK.getStateFromMeta(1), MapColor.STONE, 1.5F, 6.0F, true, true, true);
        if (SMOOTH_SANDSTONE != null) {
            stoneFamily(registry, "smooth_sandstone", SMOOTH_SANDSTONE.getDefaultState(), MapColor.SAND, 2.0F, 6.0F, true, true, false);
            stoneFamily(registry, "smooth_red_sandstone", SMOOTH_RED_SANDSTONE.getDefaultState(), MapColor.ADOBE, 2.0F, 6.0F, true, true, false);
            stoneFamily(registry, "smooth_quartz", SMOOTH_QUARTZ.getDefaultState(), MapColor.QUARTZ, 2.0F, 6.0F, true, true, false);
        }
        stoneFamily(registry, "end_stone_brick", Blocks.END_BRICKS.getDefaultState(), MapColor.SAND, 3.0F, 9.0F, true, true, true);
        stoneFamily(registry, "red_nether_brick", Blocks.RED_NETHER_BRICK.getDefaultState(), MapColor.NETHERRACK, 2.0F, 6.0F, true, true, true);
        stoneFamily(registry, "cut_sandstone", Blocks.SANDSTONE.getStateFromMeta(2), MapColor.SAND, 2.0F, 6.0F, false, true, false);
        stoneFamily(registry, "cut_red_sandstone", Blocks.RED_SANDSTONE.getStateFromMeta(2), MapColor.ADOBE, 2.0F, 6.0F, false, true, false);
        stoneFamily(registry, "brick", Blocks.BRICK_BLOCK.getDefaultState(), MapColor.RED, 2.0F, 6.0F, false, false, true);
        stoneFamily(registry, "prismarine", Blocks.PRISMARINE.getDefaultState(), MapColor.CYAN, 1.5F, 6.0F, false, false, true);
        stoneFamily(registry, "red_sandstone", Blocks.RED_SANDSTONE.getDefaultState(), MapColor.ADOBE, 0.8F, 0.8F, false, false, true);
        stoneFamily(registry, "sandstone", Blocks.SANDSTONE.getDefaultState(), MapColor.SAND, 0.8F, 0.8F, false, false, true);
        stoneFamily(registry, "stone_brick", Blocks.STONEBRICK.getDefaultState(), MapColor.STONE, 1.5F, 6.0F, false, false, true);
        stoneFamily(registry, "nether_brick", Blocks.NETHER_BRICK.getDefaultState(), MapColor.NETHERRACK, 2.0F, 6.0F, false, false, true);
    }

    /** A stone's stairs (from its state), slab and wall, as 1.14 and 1.16 add them; the slab's hardness is 1.16's. */
    private static void stoneFamily(IForgeRegistry<Block> registry, String prefix, net.minecraft.block.state.IBlockState base, MapColor mapColor, float slabHardness,
                                    float slabResistance116, boolean stairs, boolean slab, boolean wall) {
        if (stairs) register(registry, prefix + "_stairs", new BlockPortiumStairs(base));
        if (slab) registerSlab(registry, prefix + "_slab", mapColor, slabHardness, slabResistance116, base.getBlock().getSoundType());
        if (wall) register(registry, prefix + "_wall", new BlockPortiumWall(base.getBlock(), mapColor));
    }

    /** 1.14's signs of 1.12's other woods (oak's is 1.12's own). */
    private static void registerWoodSigns(IForgeRegistry<Block> registry) {
        for (String wood : new String[] {"spruce", "birch", "jungle", "acacia", "dark_oak"}) {
            com.michaelsebero.portium.block.sign.PortiumSigns.Wall wall = new com.michaelsebero.portium.block.sign.PortiumSigns.Wall(wood);
            com.michaelsebero.portium.block.sign.PortiumSigns.Standing standing = new com.michaelsebero.portium.block.sign.PortiumSigns.Standing(wood);
            registerNoItem(registry, wood + "_wall_sign", wall);
            register(registry, wood + "_sign", standing,
                    block -> new com.michaelsebero.portium.item.ItemPortiumSign(standing, wall).setTranslationKey(Tags.MOD_ID + "." + wood + "_sign"));
            SIGNS.add(standing);
        }
    }

    /** Portium's standing signs (crimson, warped, and 1.14's woods), for the oak sign's recipe to narrow to oak. */
    public static final List<Block> SIGNS = new ArrayList<>();

    /** Bark matches the log side: the same colours vanilla uses for the side of each log. */
    private static MapColor barkColor(BlockPlanks.EnumType wood) {
        switch (wood) {
            case SPRUCE: return MapColor.OBSIDIAN;
            case BIRCH: return MapColor.QUARTZ;
            case JUNGLE: return MapColor.DIRT;
            case ACACIA: return MapColor.STONE;
            case DARK_OAK: return MapColor.BROWN;
            default: return MapColor.WOOD;
        }
    }

    /** Planks by wood (1.16's crimson and warped), for recipes and ore names. */
    public static final java.util.Map<String, Block> NETHER_PLANKS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, Block> NETHER_SLABS = new java.util.LinkedHashMap<>();
    public static final java.util.Map<String, Block> NETHER_STAIRS = new java.util.LinkedHashMap<>();

    /**
     * A Nether wood's set (1.16): planks, slab, stairs, fence, fence gate, door, trapdoor, button, pressure plate and
     * sign, none of which burn (Nether wood).
     */
    private static void registerNetherWood(IForgeRegistry<Block> registry, String wood, MapColor mapColor) {
        Block planks = register(registry, wood + "_planks",
                new BlockSimple(com.michaelsebero.portium.block.nether.NetherMaterials.NETHER_WOOD, mapColor, SoundType.WOOD).setHardness(2.0F).setResistance(5.0F));
        planks.setHarvestLevel("axe", 0);
        NETHER_PLANKS.put(wood, planks);
        BlockPortiumSlab half = new BlockPortiumSlab.Half(com.michaelsebero.portium.block.nether.NetherMaterials.NETHER_WOOD, mapColor).withSound(SoundType.WOOD);
        half.setHardness(2.0F).setResistance(5.0F);
        half.setHarvestLevel("axe", 0);
        BlockPortiumSlab doubleSlab = new BlockPortiumSlab.Double(com.michaelsebero.portium.block.nether.NetherMaterials.NETHER_WOOD, mapColor, half)
                .withSound(SoundType.WOOD);
        doubleSlab.setHardness(2.0F).setResistance(5.0F);
        doubleSlab.setHarvestLevel("axe", 0);
        register(registry, wood + "_slab", half, block -> new ItemSlab(block, half, doubleSlab));
        registerNoItem(registry, wood + "_slab_double", doubleSlab);
        NETHER_SLABS.put(wood, half);
        NETHER_STAIRS.put(wood, register(registry, wood + "_stairs", new BlockPortiumStairs(planks.getDefaultState())));
        register(registry, wood + "_fence", new com.michaelsebero.portium.block.building.BlockPortiumFence(mapColor));
        register(registry, wood + "_fence_gate", new com.michaelsebero.portium.block.building.BlockPortiumFenceGate(mapColor));
        register(registry, wood + "_door", new com.michaelsebero.portium.block.building.BlockPortiumDoor(mapColor),
                block -> new net.minecraft.item.ItemDoor(block).setTranslationKey(Tags.MOD_ID + "." + wood + "_door"));
        register(registry, wood + "_trapdoor", new BlockWoodTrapDoor(mapColor));
        register(registry, wood + "_button", new BlockWoodButton());
        register(registry, wood + "_pressure_plate", new BlockWoodPressurePlate(mapColor));
        com.michaelsebero.portium.block.sign.PortiumSigns.Wall wall = new com.michaelsebero.portium.block.sign.PortiumSigns.Wall(wood);
        com.michaelsebero.portium.block.sign.PortiumSigns.Standing standing = new com.michaelsebero.portium.block.sign.PortiumSigns.Standing(wood);
        registerNoItem(registry, wood + "_wall_sign", wall);
        register(registry, wood + "_sign", standing,
                block -> new com.michaelsebero.portium.item.ItemPortiumSign(standing, wall).setTranslationKey(Tags.MOD_ID + "." + wood + "_sign"));
        SIGNS.add(standing);
    }

    /** 1.19's mud, mangrove and froglights, and 1.20's cherry and bamboo woods. */
    private static void registerWild119(IForgeRegistry<Block> registry, PortiumConfig.Blocks enabled) {
        if (enabled.mud) {
            MUD = register(registry, "mud", new com.michaelsebero.portium.block.wild.BlockMud(PortiumSoundTypes.MUD));
            PACKED_MUD = register(registry, "packed_mud", new BlockSimple(Material.GROUND, MapColor.DIRT, PortiumSoundTypes.PACKED_MUD).setHardness(1.0F).setResistance(5.0F));
            PACKED_MUD.setHarvestLevel("pickaxe", 0);
            MUD_BRICKS = register(registry, "mud_bricks", new BlockSimple(Material.ROCK, MapColor.SILVER_STAINED_HARDENED_CLAY, PortiumSoundTypes.MUD_BRICKS)
                    .setHardness(1.5F).setResistance(5.0F));
            MUD_BRICKS.setHarvestLevel("pickaxe", 0);
            stoneFamily(registry, "mud_brick", MUD_BRICKS.getDefaultState(), MapColor.SILVER_STAINED_HARDENED_CLAY, 1.5F, 3.0F, true, true, true);
            MANGROVE_ROOTS = register(registry, "mangrove_roots", new com.michaelsebero.portium.block.wild.BlockMangroveRoots(PortiumSoundTypes.MANGROVE_ROOTS));
            Blocks.FIRE.setFireInfo(MANGROVE_ROOTS, 5, 20);
            MUDDY_MANGROVE_ROOTS = register(registry, "muddy_mangrove_roots", new BlockPortiumLog(MapColor.OBSIDIAN) {
                @Override
                public int getFlammability(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos, net.minecraft.util.EnumFacing face) {
                    return 0;
                }

                @Override
                public boolean isWood(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
                    return false;
                }
            }.setHardness(0.7F));
            MUDDY_MANGROVE_ROOTS.setHarvestLevel("shovel", 0);
            sound(MUDDY_MANGROVE_ROOTS, PortiumSoundTypes.MUDDY_MANGROVE_ROOTS);
        }
        if (enabled.mangroveWood) {
            overworldWood(registry, "mangrove", MapColor.RED, MapColor.OBSIDIAN, SoundType.WOOD, true);
            MANGROVE_LEAVES = register(registry, "mangrove_leaves", new com.michaelsebero.portium.block.wild.BlockMangroveLeaves(SoundType.PLANT));
            Blocks.FIRE.setFireInfo(MANGROVE_LEAVES, 30, 60);
            MANGROVE_PROPAGULE = register(registry, "mangrove_propagule", new com.michaelsebero.portium.block.wild.BlockMangrovePropagule(SoundType.PLANT));
            pot(registry, MANGROVE_PROPAGULE);
        }
        if (enabled.cherryWood) {
            overworldWood(registry, "cherry", MapColor.WHITE_STAINED_HARDENED_CLAY, MapColor.GRAY_STAINED_HARDENED_CLAY, PortiumSoundTypes.CHERRY_WOOD, true);
            CHERRY_LEAVES = register(registry, "cherry_leaves", new com.michaelsebero.portium.block.wild.BlockModernLeaves(() -> CHERRY_SAPLING, PortiumSoundTypes.CHERRY_LEAVES));
            Blocks.FIRE.setFireInfo(CHERRY_LEAVES, 30, 60);
            CHERRY_SAPLING = register(registry, "cherry_sapling", new com.michaelsebero.portium.block.wild.BlockModernSapling(
                    (world, random, pos) -> com.michaelsebero.portium.world.v120.feature.Trees120.cherry(world, random, pos, false,
                            com.michaelsebero.portium.world.gen.bee.BeeNests.hasFlowersNear(world, pos)), PortiumSoundTypes.CHERRY_SAPLING));
            pot(registry, CHERRY_SAPLING);
            PINK_PETALS = register(registry, "pink_petals", new com.michaelsebero.portium.block.wild.BlockPinkPetals(PortiumSoundTypes.PINK_PETALS));
            Blocks.FIRE.setFireInfo(PINK_PETALS, 60, 100);
        }
        if (enabled.bambooWood) {
            overworldWood(registry, "bamboo", MapColor.YELLOW, MapColor.GREEN, PortiumSoundTypes.BAMBOO_WOOD, false);
            Block mosaic = register(registry, "bamboo_mosaic", new BlockSimple(Material.WOOD, MapColor.YELLOW, PortiumSoundTypes.BAMBOO_WOOD).setHardness(2.0F).setResistance(5.0F));
            mosaic.setHarvestLevel("axe", 0);
            WOODS_120.put("bamboo_mosaic", mosaic);
            Blocks.FIRE.setFireInfo(mosaic, 5, 20);
            woodenSlabAndStairs(registry, "bamboo_mosaic", mosaic, MapColor.YELLOW);
        }
        if (PortiumConfig.mobs.frogs) {
            FROGSPAWN = register(registry, "frogspawn", new com.michaelsebero.portium.block.wild.BlockFrogspawn(), com.michaelsebero.portium.item.ItemPlaceOnWater::new);
            FROGSPAWN.setCreativeTab(net.minecraft.creativetab.CreativeTabs.MISC);
        }
        if (enabled.froglights) {
            for (String light : new String[] {"ochre", "verdant", "pearlescent"}) {
                MapColor color = "ochre".equals(light) ? MapColor.SAND : "verdant".equals(light) ? MapColor.GRASS : MapColor.PINK;
                Block block = register(registry, light + "_froglight", new BlockPortiumLog(color) {
                    @Override
                    public int getFlammability(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos, net.minecraft.util.EnumFacing face) {
                        return 0;
                    }

                    @Override
                    public int getFireSpreadSpeed(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos, net.minecraft.util.EnumFacing face) {
                        return 0;
                    }

                    @Override
                    public boolean isWood(net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
                        return false;
                    }

                    @Override
                    public boolean canSustainLeaves(net.minecraft.block.state.IBlockState state, net.minecraft.world.IBlockAccess world, net.minecraft.util.math.BlockPos pos) {
                        return false;
                    }
                }.setHardness(0.3F).setLightLevel(1.0F));
                block.setHarvestLevel("axe", -1);
                sound(block, PortiumSoundTypes.FROGLIGHT);
                block.setCreativeTab(net.minecraft.creativetab.CreativeTabs.DECORATIONS);
                WOODS_120.put(light + "_froglight", block);
            }
            REINFORCED_DEEPSLATE = register(registry, "reinforced_deepslate", new BlockSimple(Material.ROCK, MapColor.BLACK, SoundType.STONE) {
                @Override
                public net.minecraft.item.Item getItemDropped(net.minecraft.block.state.IBlockState state, java.util.Random random, int fortune) {
                    return net.minecraft.init.Items.AIR;
                }

                @Override
                public net.minecraft.block.material.EnumPushReaction getPushReaction(net.minecraft.block.state.IBlockState state) {
                    return net.minecraft.block.material.EnumPushReaction.BLOCK;
                }
            }.setHardness(55.0F).setResistance(1200.0F * 5.0F / 3.0F));
        }
    }

    /**
     * An Overworld wood set of 1.19 and 1.20: logs and wood with their stripped blocks (bamboo: a block of bamboo and its
     * stripped block), planks, stairs, slab, fence, fence gate, door, trapdoor, button, pressure plate and sign, all
     * burning as wood does.
     */
    private static void overworldWood(IForgeRegistry<Block> registry, String wood, MapColor planksColor, MapColor barkColor, SoundType sound, boolean trees) {
        String[][] logs = trees ? new String[][] {{wood + "_log", "stripped_" + wood + "_log"}, {wood + "_wood", "stripped_" + wood + "_wood"}}
                : new String[][] {{wood + "_block", "stripped_" + wood + "_block"}};
        for (String[] pair : logs) {
            boolean bark = pair[0].endsWith("_wood");
            Block log = register(registry, pair[0], new BlockPortiumLog(bark ? barkColor : planksColor));
            Block stripped = register(registry, pair[1], new BlockPortiumLog(planksColor));
            sound(log, sound);
            sound(stripped, sound);
            WOODS_120.put(pair[0], log);
            WOODS_120.put(pair[1], stripped);
            STRIPPED_120.put(log, stripped);
        }
        Block planks = register(registry, wood + "_planks", new BlockSimple(Material.WOOD, planksColor, sound).setHardness(2.0F).setResistance(5.0F));
        planks.setHarvestLevel("axe", 0);
        WOODS_120.put(wood + "_planks", planks);
        Blocks.FIRE.setFireInfo(planks, 5, 20);
        woodenSlabAndStairs(registry, wood, planks, planksColor);
        Block fence = register(registry, wood + "_fence", new com.michaelsebero.portium.block.building.BlockPortiumFence(planksColor));
        Block gate = register(registry, wood + "_fence_gate", new com.michaelsebero.portium.block.building.BlockPortiumFenceGate(planksColor));
        Blocks.FIRE.setFireInfo(fence, 5, 20);
        Blocks.FIRE.setFireInfo(gate, 5, 20);
        Block door = register(registry, wood + "_door", new com.michaelsebero.portium.block.building.BlockPortiumDoor(planksColor),
                block -> new net.minecraft.item.ItemDoor(block).setTranslationKey(Tags.MOD_ID + "." + wood + "_door"));
        Block trapdoor = register(registry, wood + "_trapdoor", new BlockWoodTrapDoor(planksColor));
        Block button = register(registry, wood + "_button", new BlockWoodButton());
        Block plate = register(registry, wood + "_pressure_plate", new BlockWoodPressurePlate(planksColor));
        com.michaelsebero.portium.block.sign.PortiumSigns.Wall wall = new com.michaelsebero.portium.block.sign.PortiumSigns.Wall(wood);
        com.michaelsebero.portium.block.sign.PortiumSigns.Standing standing = new com.michaelsebero.portium.block.sign.PortiumSigns.Standing(wood);
        registerNoItem(registry, wood + "_wall_sign", wall);
        register(registry, wood + "_sign", standing,
                block -> new com.michaelsebero.portium.item.ItemPortiumSign(standing, wall).setTranslationKey(Tags.MOD_ID + "." + wood + "_sign"));
        SIGNS.add(standing);
        for (Block block : new Block[] {fence, gate, door, trapdoor, button, plate, wall, standing}) sound(block, sound);
        // 1.20's cherry and bamboo sets sound their own when used (1.19's mangrove uses the plain wooden ones).
        if (sound != SoundType.WOOD) {
            com.michaelsebero.portium.block.building.WoodSounds.give(new com.michaelsebero.portium.block.building.WoodSounds.Set(wood + "_wood"),
                    door, trapdoor, gate, button, plate);
        }
    }

    static void pot(IForgeRegistry<Block> registry, Block plant) {
        com.michaelsebero.portium.block.plant.BlockPortiumFlowerPot pot = new com.michaelsebero.portium.block.plant.BlockPortiumFlowerPot(plant);
        registerNoItem(registry, "potted_" + plant.getRegistryName().getPath(), pot);
        com.michaelsebero.portium.block.plant.FlowerPots.register(plant, pot);
    }

    static void sound(Block block, SoundType sound) {
        ((com.michaelsebero.portium.mixin.accessor.BlockSoundAccessor) block).portium$setSoundType(sound);
    }

    /** Wooden stairs and slab (and its double) named after {@code prefix}, burning as planks do. */
    private static void woodenSlabAndStairs(IForgeRegistry<Block> registry, String prefix, Block planks, MapColor mapColor) {
        BlockPortiumSlab half = new BlockPortiumSlab.Half(Material.WOOD, mapColor).withSound(planks.getSoundType());
        half.setHardness(2.0F).setResistance(5.0F);
        half.setHarvestLevel("axe", 0);
        BlockPortiumSlab doubleSlab = new BlockPortiumSlab.Double(Material.WOOD, mapColor, half).withSound(planks.getSoundType());
        doubleSlab.setHardness(2.0F).setResistance(5.0F);
        doubleSlab.setHarvestLevel("axe", 0);
        register(registry, prefix + "_slab", half, block -> new ItemSlab(block, half, doubleSlab));
        registerNoItem(registry, prefix + "_slab_double", doubleSlab);
        Block stairs = register(registry, prefix + "_stairs", new BlockPortiumStairs(planks.getDefaultState()));
        sound(stairs, planks.getSoundType());
        WOODS_120.put(prefix + "_slab", half);
        WOODS_120.put(prefix + "_stairs", stairs);
        for (Block block : new Block[] {half, doubleSlab, stairs}) Blocks.FIRE.setFireInfo(block, 5, 20);
    }

    private static BlockPortiumSlab registerSlab(IForgeRegistry<Block> registry, String name, MapColor mapColor) {
        return registerSlab(registry, name, mapColor, 1.5F, 6.0F, SoundType.STONE);
    }

    /** A stone slab and its double block, with 1.16's hardness and blast resistance. */
    private static BlockPortiumSlab registerSlab(IForgeRegistry<Block> registry, String name, MapColor mapColor, float hardness, float resistance116,
                                                 SoundType sound) {
        BlockPortiumSlab half = new BlockPortiumSlab.Half(Material.ROCK, mapColor).withSound(sound);
        half.setHardness(hardness).setResistance(resistance116 * 5.0F / 3.0F);
        half.setHarvestLevel("pickaxe", 0);
        BlockPortiumSlab doubleSlab = new BlockPortiumSlab.Double(Material.ROCK, mapColor, half).withSound(sound);
        doubleSlab.setHardness(hardness).setResistance(resistance116 * 5.0F / 3.0F);
        doubleSlab.setHarvestLevel("pickaxe", 0);
        register(registry, name, half, block -> new ItemSlab(block, half, doubleSlab));
        registerNoItem(registry, name + "_double", doubleSlab);
        return half;
    }

    static <T extends Block> T register(IForgeRegistry<Block> registry, String name, T block) {
        return register(registry, name, block, ItemBlock::new);
    }

    static <T extends Block> T register(IForgeRegistry<Block> registry, String name, T block, Function<Block, Item> itemFactory) {
        registerNoItem(registry, name, block);
        ITEM_BLOCKS.put(block, itemFactory);
        return block;
    }

    static <T extends Block> T registerNoItem(IForgeRegistry<Block> registry, String name, T block) {
        block.setRegistryName(PortiumNames.of(registry, name));
        block.setTranslationKey(Tags.MOD_ID + "." + name);
        registry.register(block);
        PortiumNames.alias(registry, block.getRegistryName());
        ALL.add(block);
        return block;
    }

    private PortiumBlocks() {}
}

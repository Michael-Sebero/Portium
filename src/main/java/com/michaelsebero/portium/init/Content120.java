package com.michaelsebero.portium.init;

import java.util.LinkedHashMap;
import java.util.Map;

import com.michaelsebero.portium.PortiumConfig;
import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.block.sign.PortiumHangingSigns;
import com.michaelsebero.portium.block.v120.BlockBrushable;
import com.michaelsebero.portium.block.v120.BlockChiseledBookshelf;
import com.michaelsebero.portium.block.v120.BlockDecoratedPot;
import com.michaelsebero.portium.block.v120.BlockPitcherCrop;
import com.michaelsebero.portium.block.v120.BlockPitcherPlant;
import com.michaelsebero.portium.block.v120.BlockTorchflowerCrop;
import com.michaelsebero.portium.block.v120.DecoratedPots;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.registries.IForgeRegistry;

/**
 * 1.20's remaining blocks and items: hanging signs, the chiseled bookshelf, archaeology (suspicious sand and gravel,
 * the brush, sherds, the decorated pot), the calibrated sculk sensor and the sniffer's plants.
 */
public final class Content120 {

    /** 1.20's hanging sign woods, with the sound each hangs with. */
    public static final String[] HANGING_WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "crimson", "warped", "mangrove", "cherry", "bamboo"};

    public static final Map<String, Block> HANGING_SIGNS = new LinkedHashMap<>();
    public static Block CHISELED_BOOKSHELF;
    public static Block DECORATED_POT;
    public static Block SUSPICIOUS_SAND;
    public static Block SUSPICIOUS_GRAVEL;
    public static Block CALIBRATED_SCULK_SENSOR;
    public static Block TORCHFLOWER;
    public static Block TORCHFLOWER_CROP;
    public static Block PITCHER_CROP;
    public static Block PITCHER_PLANT;

    public static Item BRUSH;
    public static final Map<String, Item> SHERDS = new LinkedHashMap<>();
    public static Item TORCHFLOWER_SEEDS;
    public static Item PITCHER_POD;
    public static Block SNIFFER_EGG;
    /** Boats by wood index ({@link com.michaelsebero.portium.entity.vehicle.EntityBoat120#WOODS}); 1.12's own woods' plain boats are vanilla's. */
    public static final Item[] BOATS = new Item[9];
    public static final Item[] CHEST_BOATS = new Item[9];
    public static Item GOAT_HORN;
    public static Item ECHO_SHARD;
    public static Item RECOVERY_COMPASS;
    public static Item DISC_FRAGMENT_5;
    public static Item MUSIC_DISC_5;
    public static Item MUSIC_DISC_RELIC;
    /** Smithing templates by pattern, and "netherite_upgrade". */
    public static final Map<String, Item> TEMPLATES = new LinkedHashMap<>();

    /** The item a boat of this wood drops (and is placed from); null where none is registered. */
    @javax.annotation.Nullable
    public static Item boatItem(int wood, boolean chest) {
        if (chest) return CHEST_BOATS[wood];
        if (BOATS[wood] != null) return BOATS[wood];
        switch (wood) {
            case 1: return net.minecraft.init.Items.SPRUCE_BOAT;
            case 2: return net.minecraft.init.Items.BIRCH_BOAT;
            case 3: return net.minecraft.init.Items.JUNGLE_BOAT;
            case 4: return net.minecraft.init.Items.ACACIA_BOAT;
            case 5: return net.minecraft.init.Items.DARK_OAK_BOAT;
            default: return net.minecraft.init.Items.BOAT;
        }
    }

    static void registerBlocks(IForgeRegistry<Block> registry, PortiumConfig.Blocks enabled) {
        if (enabled.hangingSigns) {
            for (String wood : HANGING_WOODS) {
                if (wood.equals("crimson") || wood.equals("warped")) {
                    if (!enabled.netherWoods) continue;
                } else if (wood.equals("mangrove") && !enabled.mangroveWood || wood.equals("cherry") && !enabled.cherryWood || wood.equals("bamboo") && !enabled.bambooWood) {
                    continue;
                }
                SoundType sound = wood.equals("crimson") || wood.equals("warped") ? PortiumSoundTypes.NETHER_WOOD_HANGING_SIGN
                        : wood.equals("bamboo") ? PortiumSoundTypes.BAMBOO_WOOD_HANGING_SIGN : wood.equals("cherry") ? PortiumSoundTypes.CHERRY_WOOD_HANGING_SIGN
                        : PortiumSoundTypes.HANGING_SIGN;
                PortiumHangingSigns.Ceiling ceiling = new PortiumHangingSigns.Ceiling(wood, sound);
                PortiumHangingSigns.Wall wall = new PortiumHangingSigns.Wall(wood, sound);
                PortiumBlocks.registerNoItem(registry, wood + "_wall_hanging_sign", wall);
                PortiumBlocks.register(registry, wood + "_hanging_sign", ceiling,
                        block -> new com.michaelsebero.portium.item.ItemHangingSign(ceiling, wall).setTranslationKey(Tags.MOD_ID + "." + wood + "_hanging_sign"));
                HANGING_SIGNS.put(wood, ceiling);
                if (!wood.equals("crimson") && !wood.equals("warped")) {
                    Blocks.FIRE.setFireInfo(ceiling, 5, 20);
                    Blocks.FIRE.setFireInfo(wall, 5, 20);
                }
            }
            if (!HANGING_SIGNS.isEmpty()) {
                GameRegistry.registerTileEntity(com.michaelsebero.portium.tile.TileEntityHangingSign.class, new ResourceLocation(Tags.MOD_ID, "hanging_sign"));
            }
        }
        if (enabled.chiseledBookshelf) {
            CHISELED_BOOKSHELF = PortiumBlocks.register(registry, "chiseled_bookshelf", new BlockChiseledBookshelf());
            Blocks.FIRE.setFireInfo(CHISELED_BOOKSHELF, 30, 20);
            GameRegistry.registerTileEntity(com.michaelsebero.portium.block.v120.TileEntityChiseledBookshelf.class, new ResourceLocation(Tags.MOD_ID, "chiseled_bookshelf"));
        }
        if (enabled.archaeology) {
            DECORATED_POT = PortiumBlocks.register(registry, "decorated_pot", new BlockDecoratedPot(), ItemDecoratedPot::new);
            SUSPICIOUS_SAND = PortiumBlocks.register(registry, "suspicious_sand", new BlockBrushable(Blocks.SAND, MapColor.SAND, PortiumSoundTypes.SUSPICIOUS_SAND,
                    PortiumSounds.ITEM_BRUSH_BRUSHING_SAND, PortiumSounds.ITEM_BRUSH_BRUSHING_SAND_COMPLETE));
            SUSPICIOUS_GRAVEL = PortiumBlocks.register(registry, "suspicious_gravel", new BlockBrushable(Blocks.GRAVEL, MapColor.STONE, PortiumSoundTypes.SUSPICIOUS_GRAVEL,
                    PortiumSounds.ITEM_BRUSH_BRUSHING_GRAVEL, PortiumSounds.ITEM_BRUSH_BRUSHING_GRAVEL_COMPLETE));
            GameRegistry.registerTileEntity(com.michaelsebero.portium.block.v120.TileEntityDecoratedPot.class, new ResourceLocation(Tags.MOD_ID, "decorated_pot"));
            GameRegistry.registerTileEntity(com.michaelsebero.portium.block.v120.TileEntityBrushable.class, new ResourceLocation(Tags.MOD_ID, "brushable_block"));
        }
        if (enabled.calibratedSculkSensor && enabled.sculkSensor && enabled.amethyst) {
            CALIBRATED_SCULK_SENSOR = PortiumBlocks.register(registry, "calibrated_sculk_sensor", new com.michaelsebero.portium.block.sculk.BlockCalibratedSculkSensor());
            GameRegistry.registerTileEntity(com.michaelsebero.portium.block.sculk.BlockCalibratedSculkSensor.Tile.class, new ResourceLocation(Tags.MOD_ID, "calibrated_sculk_sensor"));
        }
        if (enabled.snifferPlants) {
            TORCHFLOWER = PortiumBlocks.register(registry, "torchflower", new com.michaelsebero.portium.block.plant.BlockPortiumFlower(net.minecraft.init.MobEffects.NIGHT_VISION, 5));
            PortiumBlocks.pot(registry, TORCHFLOWER);
            TORCHFLOWER_CROP = PortiumBlocks.registerNoItem(registry, "torchflower_crop", new BlockTorchflowerCrop(() -> TORCHFLOWER, () -> TORCHFLOWER_SEEDS));
            PITCHER_PLANT = PortiumBlocks.register(registry, "pitcher_plant", new BlockPitcherPlant());
            PITCHER_CROP = PortiumBlocks.registerNoItem(registry, "pitcher_crop", new BlockPitcherCrop(() -> PITCHER_POD, () -> Item.getItemFromBlock(PITCHER_PLANT)));
            for (Block block : new Block[] {TORCHFLOWER, PITCHER_PLANT}) Blocks.FIRE.setFireInfo(block, 60, 100);
            if (PortiumConfig.mobs.sniffers) SNIFFER_EGG = PortiumBlocks.register(registry, "sniffer_egg", new com.michaelsebero.portium.block.v120.BlockSnifferEgg());
        }
    }

    static void registerItems(IForgeRegistry<Item> registry) {
        if (SUSPICIOUS_SAND != null) {
            BRUSH = PortiumItems.register(registry, "brush", new com.michaelsebero.portium.item.ItemBrush());
            for (String sherd : DecoratedPots.SHERDS) {
                SHERDS.put(sherd, PortiumItems.register(registry, sherd + "_pottery_sherd", new Item().setCreativeTab(CreativeTabs.MATERIALS)));
            }
        }
        if (TORCHFLOWER_CROP != null) {
            TORCHFLOWER_SEEDS = PortiumItems.register(registry, "torchflower_seeds", new ItemSeeds(TORCHFLOWER_CROP, Blocks.FARMLAND));
            PITCHER_POD = PortiumItems.register(registry, "pitcher_pod", new ItemSeeds(PITCHER_CROP, Blocks.FARMLAND));
        }
        PortiumConfig.Items items = PortiumConfig.items;
        if (items.boats120) {
            String[] woods = com.michaelsebero.portium.entity.vehicle.EntityBoat120.WOODS;
            for (int wood = 0; wood < woods.length; wood++) {
                boolean modern = wood >= 6;
                if (modern && PortiumBlocks.WOODS_120.get(woods[wood] + "_planks") == null) continue;
                if (modern) {
                    BOATS[wood] = PortiumItems.register(registry, wood == 8 ? "bamboo_raft" : woods[wood] + "_boat",
                            new com.michaelsebero.portium.item.ItemBoat120(wood, false));
                }
                CHEST_BOATS[wood] = PortiumItems.register(registry, wood == 8 ? "bamboo_chest_raft" : woods[wood] + "_chest_boat",
                        new com.michaelsebero.portium.item.ItemBoat120(wood, true));
            }
        }
        if (items.goatHorns && PortiumConfig.mobs.goats) GOAT_HORN = PortiumItems.register(registry, "goat_horn", new com.michaelsebero.portium.item.ItemGoatHorn());
        if (items.recoveryCompass) {
            ECHO_SHARD = PortiumItems.register(registry, "echo_shard", new Item().setCreativeTab(CreativeTabs.MATERIALS));
            RECOVERY_COMPASS = PortiumItems.register(registry, "recovery_compass", new com.michaelsebero.portium.item.ItemRecoveryCompass());
        }
        if (items.discs120) {
            DISC_FRAGMENT_5 = PortiumItems.register(registry, "disc_fragment_5", new com.michaelsebero.portium.item.ItemDiscFragment());
            MUSIC_DISC_5 = PortiumItems.register(registry, "music_disc_5", new com.michaelsebero.portium.item.ItemMusicDisc116("5", PortiumSounds.MUSIC_DISC_5));
            MUSIC_DISC_RELIC = PortiumItems.register(registry, "music_disc_relic",
                    new com.michaelsebero.portium.item.ItemMusicDisc116("relic", PortiumSounds.MUSIC_DISC_RELIC));
        }
        if (items.smithingTemplates && PortiumBlocks.SMITHING_TABLE != null) {
            if (PortiumItems.NETHERITE_INGOT != null) {
                TEMPLATES.put("netherite_upgrade", PortiumItems.register(registry, "netherite_upgrade_smithing_template",
                        new com.michaelsebero.portium.item.ItemSmithingTemplate(null)));
            }
            for (String pattern : com.michaelsebero.portium.item.trim.ArmorTrims.PATTERNS) {
                TEMPLATES.put(pattern, PortiumItems.register(registry, pattern + "_armor_trim_smithing_template",
                        new com.michaelsebero.portium.item.ItemSmithingTemplate(pattern)));
            }
        }
        if (items.golemEggs) addVanillaEggs();
    }

    /** 1.20's spawn eggs for vanilla's golems and bosses: 1.12's spawn egg makes any entity with an egg entry. */
    private static void addVanillaEggs() {
        egg("villager_golem", 14405058, 7643954);
        egg("snowman", 14283506, 8496292);
        egg("wither", 1315860, 5075616);
        egg("ender_dragon", 1842204, 14711290);
    }

    private static void egg(String name, int primary, int secondary) {
        ResourceLocation id = new ResourceLocation(name);
        if (!net.minecraft.entity.EntityList.ENTITY_EGGS.containsKey(id)) {
            net.minecraft.entity.EntityList.ENTITY_EGGS.put(id, new net.minecraft.entity.EntityList.EntityEggInfo(id, primary, secondary));
        }
    }

    static void registerRecipes(IForgeRegistry<net.minecraft.item.crafting.IRecipe> registry) {
        if (DECORATED_POT != null) {
            registry.register(new com.michaelsebero.portium.block.v120.RecipeDecoratedPot(Item.getItemFromBlock(DECORATED_POT))
                    .setRegistryName(new ResourceLocation(Tags.MOD_ID, "decorated_pot")));
        }
    }

    /** The decorated pot's item: placed with its faces; the faces that aren't brick listed below its name. */
    static final class ItemDecoratedPot extends ItemBlock {
        ItemDecoratedPot(Block block) {
            super(block);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, World world, java.util.List<String> tooltip, ITooltipFlag flag) {
            Item[] faces = DecoratedPots.load(stack.getSubCompound("BlockEntityTag"));
            if (DecoratedPots.isPlain(faces)) return;
            tooltip.add("");
            for (int i : new int[] {3, 1, 2, 0}) tooltip.add(TextFormatting.GRAY + I18n.translateToLocal(faces[i].getTranslationKey() + ".name"));
        }

        @Override
        public boolean placeBlockAt(ItemStack stack, net.minecraft.entity.player.EntityPlayer player, World world, net.minecraft.util.math.BlockPos pos,
                                    net.minecraft.util.EnumFacing side, float hitX, float hitY, float hitZ, net.minecraft.block.state.IBlockState newState) {
            if (!super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, newState)) return false;
            net.minecraft.tileentity.TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof com.michaelsebero.portium.block.v120.TileEntityDecoratedPot) {
                ((com.michaelsebero.portium.block.v120.TileEntityDecoratedPot) tile).setFaces(DecoratedPots.load(stack.getSubCompound("BlockEntityTag")));
            }
            return true;
        }
    }

    private Content120() {}
}

package com.michaelsebero.portium.init;

import net.minecraft.block.SoundType;

public final class PortiumSoundTypes {

    public static final SoundType CORAL = new SoundType(1.0F, 1.0F, PortiumSounds.BLOCK_CORAL_BLOCK_BREAK, PortiumSounds.BLOCK_CORAL_BLOCK_STEP,
            PortiumSounds.BLOCK_CORAL_BLOCK_PLACE, PortiumSounds.BLOCK_CORAL_BLOCK_HIT, PortiumSounds.BLOCK_CORAL_BLOCK_FALL);

    public static final SoundType WET_GRASS = new SoundType(1.0F, 1.0F, PortiumSounds.BLOCK_WET_GRASS_BREAK, PortiumSounds.BLOCK_WET_GRASS_STEP,
            PortiumSounds.BLOCK_WET_GRASS_PLACE, PortiumSounds.BLOCK_WET_GRASS_HIT, PortiumSounds.BLOCK_WET_GRASS_FALL);

    // 1.16's, whose events come whole from 1.16.5's sounds.json (see tools/genres.py).
    public static final SoundType NYLIUM = v116("nylium");
    public static final SoundType HYPHAE = v116("stem");
    public static final SoundType WART = v116("wart_block");
    public static final SoundType SHROOMLIGHT = v116("shroomlight");
    public static final SoundType FUNGUS = v116("fungus");
    public static final SoundType SCAFFOLDING = v116("scaffolding");
    public static final SoundType HONEY = v116("honey_block");
    public static final SoundType ROOT = v116("roots");
    public static final SoundType NETHER_VINE = v116("weeping_vines");
    public static final SoundType NETHER_SPROUT = v116("nether_sprouts");
    public static final SoundType SOUL_SOIL = v116("soul_soil");
    public static final SoundType SOUL_SAND = v116("soul_sand");
    public static final SoundType NETHERRACK = v116("netherrack");
    public static final SoundType BASALT = v116("basalt");
    public static final SoundType ANCIENT_DEBRIS = v116("ancient_debris");
    public static final SoundType NETHER_GOLD = v116("nether_gold_ore");
    public static final SoundType GILDED_BLACKSTONE = v116("gilded_blackstone");
    public static final SoundType NETHER_ORE = v116("nether_ore");
    public static final SoundType NETHERITE = v116("netherite_block");
    public static final SoundType LANTERN = v116("lantern");
    public static final SoundType CHAIN = v116("chain");
    public static final SoundType LODESTONE = v116("lodestone");
    public static final SoundType BAMBOO = v116("bamboo");
    /** 1.14 mixes these with other blocks' events, as 1.14's own sound types do. */
    public static final SoundType BAMBOO_SAPLING = new SoundType(1.0F, 1.0F, PortiumSounds.create("block.bamboo_sapling.break"), BAMBOO.getStepSound(),
            PortiumSounds.create("block.bamboo_sapling.place"), PortiumSounds.create("block.bamboo_sapling.hit"), BAMBOO.getFallSound());
    public static final SoundType SWEET_BERRY_BUSH = new SoundType(1.0F, 1.0F, PortiumSounds.create("block.sweet_berry_bush.break"),
            net.minecraft.init.SoundEvents.BLOCK_GRASS_STEP, PortiumSounds.create("block.sweet_berry_bush.place"), net.minecraft.init.SoundEvents.BLOCK_GRASS_HIT,
            net.minecraft.init.SoundEvents.BLOCK_GRASS_FALL);

    // 1.19 and 1.20's, from 1.20.1's sounds.json (tools/add_sounds120.py).
    public static final SoundType CHERRY_WOOD = v116("cherry_wood");
    public static final SoundType CHERRY_LEAVES = v116("cherry_leaves");
    public static final SoundType BAMBOO_WOOD = v116("bamboo_wood");
    public static final SoundType MUD = v116("mud");
    public static final SoundType MUD_BRICKS = v116("mud_bricks");
    public static final SoundType PACKED_MUD = v116("packed_mud");
    public static final SoundType MANGROVE_ROOTS = v116("mangrove_roots");
    public static final SoundType MUDDY_MANGROVE_ROOTS = v116("muddy_mangrove_roots");
    public static final SoundType FROGLIGHT = v116("froglight");
    public static final SoundType CHERRY_SAPLING = v116("cherry_sapling");
    public static final SoundType PINK_PETALS = v116("pink_petals");
    public static final SoundType FROGSPAWN = v116("frogspawn");

    // 1.17's, from 1.18.2's sounds.json (tools/add_sounds118.py).
    public static final SoundType DEEPSLATE = v116("deepslate");
    public static final SoundType POLISHED_DEEPSLATE = v116("polished_deepslate");
    public static final SoundType DEEPSLATE_BRICKS = v116("deepslate_bricks");
    public static final SoundType DEEPSLATE_TILES = v116("deepslate_tiles");
    public static final SoundType TUFF = v116("tuff");
    public static final SoundType CALCITE = v116("calcite");
    public static final SoundType COPPER = v116("copper");
    public static final SoundType AMETHYST = v116("amethyst_block");
    public static final SoundType AMETHYST_CLUSTER = v116("amethyst_cluster");
    public static final SoundType MOSS = v116("moss");
    public static final SoundType MOSS_CARPET = v116("moss_carpet");
    public static final SoundType AZALEA = v116("azalea");
    public static final SoundType FLOWERING_AZALEA = v116("flowering_azalea");
    public static final SoundType AZALEA_LEAVES = v116("azalea_leaves");
    public static final SoundType ROOTED_DIRT = v116("rooted_dirt");
    public static final SoundType HANGING_ROOTS = v116("hanging_roots");
    public static final SoundType SPORE_BLOSSOM = v116("spore_blossom");
    public static final SoundType CAVE_VINES = v116("cave_vines");
    public static final SoundType BIG_DRIPLEAF = v116("big_dripleaf");
    public static final SoundType SMALL_DRIPLEAF = v116("small_dripleaf");
    public static final SoundType POINTED_DRIPSTONE = v116("pointed_dripstone");
    public static final SoundType DRIPSTONE_BLOCK = v116("dripstone_block");
    public static final SoundType POWDER_SNOW = v116("powder_snow");
    public static final SoundType CANDLE = v116("candle");
    public static final SoundType SCULK_SENSOR = v116("sculk_sensor");
    public static final SoundType HANGING_SIGN = v116("hanging_sign");
    public static final SoundType NETHER_WOOD_HANGING_SIGN = v116("nether_wood_hanging_sign");
    public static final SoundType BAMBOO_WOOD_HANGING_SIGN = v116("bamboo_wood_hanging_sign");
    public static final SoundType CHERRY_WOOD_HANGING_SIGN = v116("cherry_wood_hanging_sign");
    public static final SoundType CHISELED_BOOKSHELF = v116("chiseled_bookshelf");
    public static final SoundType SUSPICIOUS_SAND = v116("suspicious_sand");
    public static final SoundType SUSPICIOUS_GRAVEL = v116("suspicious_gravel");
    public static final SoundType DECORATED_POT = v116("decorated_pot");
    public static final SoundType DECORATED_POT_CRACKED = new SoundType(1.0F, 1.0F, PortiumSounds.BLOCK_DECORATED_POT_SHATTER, DECORATED_POT.getStepSound(),
            DECORATED_POT.getPlaceSound(), DECORATED_POT.getHitSound(), DECORATED_POT.getFallSound());
    public static final SoundType SCULK = v116("sculk");
    public static final SoundType SCULK_VEIN = v116("sculk_vein");
    public static final SoundType SCULK_CATALYST = v116("sculk_catalyst");
    public static final SoundType SCULK_SHRIEKER = v116("sculk_shrieker");
    /** Glow lichen: grass, with vine steps. */
    public static final SoundType GLOW_LICHEN = new SoundType(1.0F, 1.0F, net.minecraft.init.SoundEvents.BLOCK_GRASS_BREAK, PortiumSounds.create("block.vine.step"),
            net.minecraft.init.SoundEvents.BLOCK_GRASS_PLACE, net.minecraft.init.SoundEvents.BLOCK_GRASS_HIT, net.minecraft.init.SoundEvents.BLOCK_GRASS_FALL);
    // As 1.18.2 has them: the large bud breaks with the medium bud's sounds and the medium bud with the large's.
    public static final SoundType SMALL_AMETHYST_BUD = bud("small");
    public static final SoundType MEDIUM_AMETHYST_BUD = bud("large");
    public static final SoundType LARGE_AMETHYST_BUD = bud("medium");

    /** An amethyst bud: its own break and place sounds, the cluster's others. */
    private static SoundType bud(String size) {
        String prefix = "block." + size + "_amethyst_bud.";
        return new SoundType(1.0F, 1.0F, PortiumSounds.create(prefix + "break"), AMETHYST_CLUSTER.getStepSound(), PortiumSounds.create(prefix + "place"),
                AMETHYST_CLUSTER.getHitSound(), AMETHYST_CLUSTER.getFallSound());
    }

    /** A sound type whose five events are {@code block.<name>.break/step/place/hit/fall}, as 1.16 names them. */
    private static SoundType v116(String name) {
        String prefix = "block." + name + ".";
        return new SoundType(1.0F, 1.0F, PortiumSounds.create(prefix + "break"), PortiumSounds.create(prefix + "step"),
                PortiumSounds.create(prefix + "place"), PortiumSounds.create(prefix + "hit"), PortiumSounds.create(prefix + "fall"));
    }

    /** Loads the class, making its sound events. */
    static void init() {}

    private PortiumSoundTypes() {}
}

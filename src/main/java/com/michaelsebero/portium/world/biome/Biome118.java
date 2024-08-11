package com.michaelsebero.portium.world.biome;

import net.minecraft.block.BlockFlower;
import net.minecraft.entity.passive.EntityDonkey;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraft.world.gen.feature.WorldGenTaiga2;

import java.util.Random;

/**
 * The biomes 1.18.2's generation added: meadows, groves, the snowy slopes and the three kinds of peaks, and the two
 * cave biomes. Their surfaces come from 1.18's surface rules, so only worlds of 1.18.2 generation place them; their
 * temperatures and rainfall are 1.18's. Goats and axolotls join their spawn lists in PortiumSpawns.
 */
public class Biome118 extends Biome {

    public enum Kind {
        MEADOW("Meadow", 0.5F, 0.8F, false),
        GROVE("Grove", -0.2F, 0.8F, true),
        SNOWY_SLOPES("Snowy Slopes", -0.3F, 0.9F, true),
        FROZEN_PEAKS("Frozen Peaks", -0.7F, 0.9F, true),
        JAGGED_PEAKS("Jagged Peaks", -0.7F, 0.9F, true),
        STONY_PEAKS("Stony Peaks", 1.0F, 0.3F, false),
        LUSH_CAVES("Lush Caves", 0.5F, 0.5F, false),
        DRIPSTONE_CAVES("Dripstone Caves", 0.8F, 0.4F, false),
        /** 1.19's and 1.20's, only in 1.20.1 generation. */
        MANGROVE_SWAMP("Mangrove Swamp", 0.8F, 0.9F, false),
        CHERRY_GROVE("Cherry Grove", 0.5F, 0.8F, false),
        /** 1.19's, deep under the low erosion of 1.20.1 generation: sculk, no mobs at all. */
        DEEP_DARK("Deep Dark", 0.8F, 0.4F, false);

        public final String displayName;
        final float temperature;
        final float rainfall;
        final boolean snow;

        Kind(String displayName, float temperature, float rainfall, boolean snow) {
            this.displayName = displayName;
            this.temperature = temperature;
            this.rainfall = rainfall;
            this.snow = snow;
        }
    }

    private static final WorldGenTaiga2 SPRUCE = new WorldGenTaiga2(false);
    public final Kind kind;

    public Biome118(Kind kind) {
        super(properties(kind));
        this.kind = kind;
        this.spawnableCreatureList.clear();
        this.decorator.treesPerChunk = -999;
        this.decorator.grassPerChunk = 0;
        this.decorator.flowersPerChunk = 0;
        switch (kind) {
            case MEADOW:
                // 1.18's meadow: donkeys, rabbits and sheep; grass and flowers, a rare tree.
                this.spawnableCreatureList.add(new SpawnListEntry(EntityDonkey.class, 1, 1, 2));
                this.spawnableCreatureList.add(new SpawnListEntry(EntityRabbit.class, 2, 2, 6));
                this.spawnableCreatureList.add(new SpawnListEntry(EntitySheep.class, 2, 2, 4));
                this.decorator.grassPerChunk = 10;
                this.decorator.flowersPerChunk = 4;
                break;
            case GROVE:
                this.spawnableCreatureList.add(new SpawnListEntry(EntityWolf.class, 8, 4, 4));
                this.spawnableCreatureList.add(new SpawnListEntry(EntityRabbit.class, 4, 2, 3));
                this.decorator.treesPerChunk = 10;
                break;
            case SNOWY_SLOPES:
                this.spawnableCreatureList.add(new SpawnListEntry(EntityRabbit.class, 4, 2, 3));
                break;
            case MANGROVE_SWAMP:
                // 1.19's: no soft disks but clay; grass, a dead bush and lily pads; mangroves and grass disks in decorate.
                this.decorator.grassPerChunk = 2;
                this.decorator.deadBushPerChunk = 1;
                this.decorator.waterlilyPerChunk = 4;
                this.decorator.sandPatchesPerChunk = 0;
                this.decorator.gravelPatchesPerChunk = 0;
                this.decorator.clayPerChunk = 1;
                break;
            case CHERRY_GROVE:
                // 1.20's: pigs, rabbits and sheep; plain grass; cherry trees and pink petals in decorate.
                this.spawnableCreatureList.add(new SpawnListEntry(net.minecraft.entity.passive.EntityPig.class, 1, 1, 2));
                this.spawnableCreatureList.add(new SpawnListEntry(EntityRabbit.class, 2, 2, 6));
                this.spawnableCreatureList.add(new SpawnListEntry(EntitySheep.class, 2, 2, 4));
                this.decorator.grassPerChunk = 5;
                break;
            case DEEP_DARK:
                this.spawnableMonsterList.clear();
                this.spawnableWaterCreatureList.clear();
                this.spawnableCaveCreatureList.clear();
                this.decorator.grassPerChunk = 1;
                this.decorator.flowersPerChunk = 2;
                break;
            case DRIPSTONE_CAVES:
            case LUSH_CAVES:
                this.decorator.grassPerChunk = 1;
                this.decorator.flowersPerChunk = 2;
                break;
            default:
                break;
        }
    }

    private static BiomeProperties properties(Kind kind) {
        BiomeProperties properties = new BiomeProperties(kind.displayName).setTemperature(kind.temperature).setRainfall(kind.rainfall);
        if (kind.snow) properties.setSnowEnabled();
        return properties;
    }

    @Override
    public WorldGenAbstractTree getRandomTreeFeature(Random random) {
        return this.kind == Kind.GROVE ? SPRUCE : super.getRandomTreeFeature(random);
    }

    @Override
    public BlockFlower.EnumFlowerType pickRandomFlower(Random random, BlockPos pos) {
        if (this.kind != Kind.MEADOW) return super.pickRandomFlower(random, pos);
        // 1.18's meadow flowers that 1.12 has: dandelions, poppies, allium, azure bluets, oxeye daisies, tulips.
        switch (random.nextInt(6)) {
            case 0: return BlockFlower.EnumFlowerType.DANDELION;
            case 1: return BlockFlower.EnumFlowerType.POPPY;
            case 2: return BlockFlower.EnumFlowerType.ALLIUM;
            case 3: return BlockFlower.EnumFlowerType.HOUSTONIA;
            case 4: return BlockFlower.EnumFlowerType.OXEYE_DAISY;
            default: return BlockFlower.EnumFlowerType.WHITE_TULIP;
        }
    }

    @Override
    public void decorate(net.minecraft.world.World world, Random random, BlockPos pos) {
        super.decorate(world, random, pos);
        if (this.kind == Kind.MANGROVE_SWAMP) com.michaelsebero.portium.world.v120.feature.Vegetation120.mangroveSwamp(world, random, pos);
        else if (this.kind == Kind.CHERRY_GROVE) com.michaelsebero.portium.world.v120.feature.Vegetation120.cherryGrove(world, random, pos,
                GRASS_COLOR_NOISE.getValue(pos.getX() / 200.0D, pos.getZ() / 200.0D));
    }

    @Override
    public int getGrassColorAtPos(BlockPos pos) {
        switch (this.kind) {
            case MEADOW: return 0x52A06B;
            case CHERRY_GROVE: return 0xB6DB61;
            // GrassColorModifier.SWAMP, as 1.12's swamp.
            case MANGROVE_SWAMP: return GRASS_COLOR_NOISE.getValue(pos.getX() * 0.0225D, pos.getZ() * 0.0225D) < -0.1D ? 0x4C763C : 0x6A7039;
            default: return super.getGrassColorAtPos(pos);
        }
    }

    @Override
    public int getFoliageColorAtPos(BlockPos pos) {
        switch (this.kind) {
            case CHERRY_GROVE: return 0xB6DB61;
            case MANGROVE_SWAMP: return 0x8DB127;
            default: return super.getFoliageColorAtPos(pos);
        }
    }

    @Override
    public int getWaterColorMultiplier() {
        switch (this.kind) {
            case MEADOW: return 0x0E4ECF;
            case CHERRY_GROVE: return 0x5DB7EF;
            case MANGROVE_SWAMP: return 0x3A7A6A;
            default: return super.getWaterColorMultiplier();
        }
    }

    /**
     * 1.18's height-adjusted temperature at a block in 1.18's coordinates: from y 80 up the air cools by 0.05 every
     * 40 blocks (1.12 cools from y 64, every 30).
     */
    public static float temperature118(float base, int x, int y, int z) {
        if (y <= 80) return base;
        float noise = (float) (TEMPERATURE_NOISE.getValue((double) ((float) x / 8.0F), (double) ((float) z / 8.0F)) * 8.0D);
        return base - (noise + (float) y - 80.0F) * 0.05F / 40.0F;
    }
}

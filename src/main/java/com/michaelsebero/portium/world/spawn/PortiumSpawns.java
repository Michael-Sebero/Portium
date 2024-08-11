package com.michaelsebero.portium.world.spawn;

import com.michaelsebero.portium.entity.fish.EntityCod;
import com.michaelsebero.portium.entity.fish.EntityPufferfish;
import com.michaelsebero.portium.entity.fish.EntitySalmon;
import com.michaelsebero.portium.entity.fish.EntityTropicalFish;
import com.michaelsebero.portium.entity.monster.EntityDrowned;
import com.michaelsebero.portium.entity.passive.EntityDolphin;
import com.michaelsebero.portium.entity.passive.EntityTurtle;
import com.michaelsebero.portium.init.PortiumBiomes;
import com.michaelsebero.portium.init.PortiumEntities;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntitySpawnPlacementRegistry;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Biomes;
import net.minecraft.world.biome.Biome;

import java.util.Arrays;
import java.util.List;

/** Where 1.13-1.16's new mobs spawn, with 1.13's per-biome spawn tables for the oceans, rivers and beaches. */
public final class PortiumSpawns {

    public static void registerPlacements() {
        List<Class<? extends EntityLiving>> swimmers = Arrays.asList(EntityCod.class, EntitySalmon.class, EntityPufferfish.class,
                EntityTropicalFish.class, EntityDolphin.class, EntityDrowned.class);
        for (Class<? extends EntityLiving> type : swimmers) {
            EntitySpawnPlacementRegistry.setPlacementType(type, EntityLiving.SpawnPlacementType.IN_WATER);
        }
        // 1.16's IN_LAVA placement, for striders.
        EntitySpawnPlacementRegistry.setPlacementType(com.michaelsebero.portium.entity.passive.EntityStrider.class,
                net.minecraftforge.common.util.EnumHelper.addSpawnPlacementType("PORTIUM_IN_LAVA",
                        (world, pos) -> world.getBlockState(pos).getMaterial() == net.minecraft.block.material.Material.LAVA));
        // 1.17's water mobs.
        EntitySpawnPlacementRegistry.setPlacementType(com.michaelsebero.portium.entity.passive.EntityGlowSquid.class, EntityLiving.SpawnPlacementType.IN_WATER);
        EntitySpawnPlacementRegistry.setPlacementType(com.michaelsebero.portium.entity.passive.EntityAxolotl.class, EntityLiving.SpawnPlacementType.IN_WATER);
    }

    public static void addBiomeSpawns() {
        water(Biomes.OCEAN, squid(1, 1, 4), entry(EntityCod.class, 10, 3, 6), entry(EntityDolphin.class, 1, 1, 2));
        water(Biomes.DEEP_OCEAN, squid(1, 1, 4), entry(EntityCod.class, 10, 3, 6), entry(EntityDolphin.class, 1, 1, 2));
        water(PortiumBiomes.COLD_OCEAN, squid(3, 1, 4), entry(EntityCod.class, 15, 3, 6), entry(EntitySalmon.class, 15, 1, 5));
        water(PortiumBiomes.DEEP_COLD_OCEAN, squid(3, 1, 4), entry(EntityCod.class, 15, 3, 6), entry(EntitySalmon.class, 15, 1, 5));
        water(PortiumBiomes.FROZEN_OCEAN, squid(1, 1, 4), entry(EntitySalmon.class, 15, 1, 5));
        water(PortiumBiomes.DEEP_FROZEN_OCEAN, squid(1, 1, 4), entry(EntitySalmon.class, 15, 1, 5));
        water(PortiumBiomes.LUKEWARM_OCEAN, squid(10, 1, 2), entry(EntityCod.class, 15, 3, 6), entry(EntityPufferfish.class, 5, 1, 3),
                entry(EntityTropicalFish.class, 25, 8, 8), entry(EntityDolphin.class, 2, 1, 2));
        water(PortiumBiomes.DEEP_LUKEWARM_OCEAN, squid(8, 1, 4), entry(EntityCod.class, 8, 3, 6), entry(EntityPufferfish.class, 5, 1, 3),
                entry(EntityTropicalFish.class, 25, 8, 8), entry(EntityDolphin.class, 2, 1, 2));
        water(PortiumBiomes.WARM_OCEAN, squid(10, 4, 4), entry(EntityPufferfish.class, 15, 1, 3), entry(EntityTropicalFish.class, 25, 8, 8));
        water(PortiumBiomes.DEEP_WARM_OCEAN, squid(10, 4, 4), entry(EntityPufferfish.class, 15, 1, 3), entry(EntityTropicalFish.class, 25, 8, 8));
        water(Biomes.RIVER, squid(2, 1, 4), entry(EntitySalmon.class, 5, 1, 5));
        water(Biomes.FROZEN_RIVER, squid(2, 1, 4), entry(EntitySalmon.class, 5, 1, 5));

        for (Biome ocean : new Biome[] {Biomes.OCEAN, Biomes.DEEP_OCEAN, PortiumBiomes.COLD_OCEAN, PortiumBiomes.DEEP_COLD_OCEAN, PortiumBiomes.FROZEN_OCEAN,
                PortiumBiomes.DEEP_FROZEN_OCEAN, PortiumBiomes.LUKEWARM_OCEAN, PortiumBiomes.DEEP_LUKEWARM_OCEAN, PortiumBiomes.WARM_OCEAN, PortiumBiomes.DEEP_WARM_OCEAN}) {
            drowned(ocean, 5);
        }
        drowned(Biomes.RIVER, 100);
        drowned(Biomes.FROZEN_RIVER, 1);

        // Foxes (1.14): 1.14's taigas, giant tree taigas and snowy taigas, with 1.12's names.
        if (PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityFox.class)) {
            for (Biome taiga : new Biome[] {Biomes.TAIGA, Biomes.TAIGA_HILLS, Biomes.MUTATED_TAIGA, Biomes.REDWOOD_TAIGA, Biomes.REDWOOD_TAIGA_HILLS,
                    Biomes.MUTATED_REDWOOD_TAIGA, Biomes.MUTATED_REDWOOD_TAIGA_HILLS, Biomes.COLD_TAIGA, Biomes.COLD_TAIGA_HILLS, Biomes.MUTATED_TAIGA_COLD}) {
                taiga.getSpawnableList(EnumCreatureType.CREATURE).add(entry(com.michaelsebero.portium.entity.passive.EntityFox.class, 8, 2, 4));
            }
        }
        // Pandas (1.14): 1.14's jungles and jungle hills (1.12 has no bamboo jungle).
        if (PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityPanda.class)) {
            for (Biome jungle : new Biome[] {Biomes.JUNGLE, Biomes.JUNGLE_HILLS}) {
                jungle.getSpawnableList(EnumCreatureType.CREATURE).add(entry(com.michaelsebero.portium.entity.passive.EntityPanda.class, 1, 1, 2));
            }
        }
        if (PortiumEntities.isRegistered(EntityTurtle.class)) {
            Biomes.BEACH.getSpawnableList(EnumCreatureType.CREATURE).add(entry(EntityTurtle.class, 5, 2, 5));
        }
        // Piglins and hoglins (1.16): the nether wastes (1.12's Hell) and the crimson forest.
        if (PortiumEntities.isRegistered(com.michaelsebero.portium.entity.monster.piglin.EntityPiglin.class)) {
            Biomes.HELL.getSpawnableList(EnumCreatureType.MONSTER).add(entry(com.michaelsebero.portium.entity.monster.piglin.EntityPiglin.class, 15, 4, 4));
            if (PortiumBiomes.CRIMSON_FOREST != null) {
                PortiumBiomes.CRIMSON_FOREST.getSpawnableList(EnumCreatureType.MONSTER)
                        .add(entry(com.michaelsebero.portium.entity.monster.piglin.EntityPiglin.class, 5, 3, 4));
            }
        }
        // Striders (1.16): in the lava seas of every Nether biome.
        if (PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityStrider.class)) {
            for (Biome nether : new Biome[] {Biomes.HELL, PortiumBiomes.CRIMSON_FOREST, PortiumBiomes.WARPED_FOREST, PortiumBiomes.SOUL_SAND_VALLEY,
                    PortiumBiomes.BASALT_DELTAS}) {
                if (nether != null) {
                    nether.getSpawnableList(EnumCreatureType.CREATURE).add(entry(com.michaelsebero.portium.entity.passive.EntityStrider.class, 60, 1, 2));
                }
            }
        }
        // Glow squids (1.17): every Overworld biome, in 1.18's own spawn group (underground water creatures), which
        // 1.12 doesn't have: they join the water creatures, and UndergroundWaterSpawns keeps them to deep water.
        if (PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityGlowSquid.class)) {
            for (Biome biome : Biome.REGISTRY) {
                if (biome.getRegistryName() == null || !"minecraft".equals(biome.getRegistryName().getNamespace())) continue;
                if (net.minecraftforge.common.BiomeDictionary.hasType(biome, net.minecraftforge.common.BiomeDictionary.Type.NETHER)
                        || net.minecraftforge.common.BiomeDictionary.hasType(biome, net.minecraftforge.common.BiomeDictionary.Type.END)) continue;
                biome.getSpawnableList(EnumCreatureType.WATER_CREATURE).add(UndergroundWaterSpawns.GLOW_SQUID);
            }
        }
        // Goats (1.17): 1.17's mountains (1.12's extreme hills and ice mountains); 1.18.2's generation has its own peaks.
        if (PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityGoat.class)) {
            for (Biome mountain : new Biome[] {Biomes.EXTREME_HILLS, Biomes.EXTREME_HILLS_WITH_TREES, Biomes.EXTREME_HILLS_EDGE, Biomes.MUTATED_EXTREME_HILLS,
                    Biomes.MUTATED_EXTREME_HILLS_WITH_TREES, Biomes.ICE_MOUNTAINS}) {
                mountain.getSpawnableList(EnumCreatureType.CREATURE).add(entry(com.michaelsebero.portium.entity.passive.EntityGoat.class, 5, 1, 3));
            }
            // 1.18.2's: the snowy slopes and the frozen and jagged peaks.
            for (com.michaelsebero.portium.world.biome.Biome118.Kind kind : new com.michaelsebero.portium.world.biome.Biome118.Kind[] {
                    com.michaelsebero.portium.world.biome.Biome118.Kind.SNOWY_SLOPES, com.michaelsebero.portium.world.biome.Biome118.Kind.FROZEN_PEAKS,
                    com.michaelsebero.portium.world.biome.Biome118.Kind.JAGGED_PEAKS}) {
                Biome biome = PortiumBiomes.BIOMES_118.get(kind);
                if (biome != null) biome.getSpawnableList(EnumCreatureType.CREATURE).add(entry(com.michaelsebero.portium.entity.passive.EntityGoat.class, 5, 1, 3));
            }
        }
        // Axolotls: lush caves (1.18 gives them their own group; here they're water creatures, kept underground by their placement).
        Biome lushCaves = PortiumBiomes.BIOMES_118.get(com.michaelsebero.portium.world.biome.Biome118.Kind.LUSH_CAVES);
        if (lushCaves != null && PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityAxolotl.class)) {
            lushCaves.getSpawnableList(EnumCreatureType.WATER_CREATURE).add(entry(com.michaelsebero.portium.entity.passive.EntityAxolotl.class, 10, 4, 6));
        }
        // The new biomes' monsters: 1.18's commonSpawns, as 1.12's plains have them.
        for (Biome biome : PortiumBiomes.BIOMES_118.values()) {
            if (biome.getSpawnableList(EnumCreatureType.MONSTER).isEmpty()) {
                biome.getSpawnableList(EnumCreatureType.MONSTER).addAll(Biomes.PLAINS.getSpawnableList(EnumCreatureType.MONSTER));
            }
        }
        // 1.19's mangrove swamp: a slime (1, 1-1) and tropical fish (25, 8) as well.
        Biome mangroveSwamp = PortiumBiomes.BIOMES_118.get(com.michaelsebero.portium.world.biome.Biome118.Kind.MANGROVE_SWAMP);
        if (mangroveSwamp != null) {
            mangroveSwamp.getSpawnableList(EnumCreatureType.MONSTER).add(entry(net.minecraft.entity.monster.EntitySlime.class, 1, 1, 1));
            water(mangroveSwamp, entry(EntityTropicalFish.class, 25, 8, 8));
        }
        // Frogs (1.19): swamps and mangrove swamps (10, 2-5); only in 1.20.1 worlds (MobVersions).
        if (PortiumEntities.isRegistered(com.michaelsebero.portium.entity.passive.EntityFrog.class)) {
            for (Biome swamp : new Biome[] {Biomes.SWAMPLAND, Biomes.MUTATED_SWAMPLAND, mangroveSwamp}) {
                if (swamp != null) swamp.getSpawnableList(EnumCreatureType.CREATURE).add(entry(com.michaelsebero.portium.entity.passive.EntityFrog.class, 10, 2, 5));
            }
        }
        if (PortiumEntities.isRegistered(com.michaelsebero.portium.entity.monster.EntityHoglin.class) && PortiumBiomes.CRIMSON_FOREST != null) {
            PortiumBiomes.CRIMSON_FOREST.getSpawnableList(EnumCreatureType.MONSTER)
                    .add(entry(com.michaelsebero.portium.entity.monster.EntityHoglin.class, 9, 3, 4));
        }
    }

    /** Replaces a biome's water creatures with 1.13's list, leaving out mobs that are switched off. */
    private static void water(Biome biome, Biome.SpawnListEntry... entries) {
        List<Biome.SpawnListEntry> list = biome.getSpawnableList(EnumCreatureType.WATER_CREATURE);
        list.clear();
        for (Biome.SpawnListEntry entry : entries) {
            if (entry.entityClass == EntitySquid.class || PortiumEntities.isRegistered(entry.entityClass)) list.add(entry);
        }
    }

    private static void drowned(Biome biome, int weight) {
        if (!PortiumEntities.isRegistered(EntityDrowned.class)) return;
        biome.getSpawnableList(EnumCreatureType.MONSTER).add(entry(EntityDrowned.class, weight, 1, 1));
    }

    private static Biome.SpawnListEntry squid(int weight, int min, int max) {
        return entry(EntitySquid.class, weight, min, max);
    }

    private static Biome.SpawnListEntry entry(Class<? extends EntityLiving> type, int weight, int min, int max) {
        return new Biome.SpawnListEntry(type, weight, min, max);
    }

    private PortiumSpawns() {}
}

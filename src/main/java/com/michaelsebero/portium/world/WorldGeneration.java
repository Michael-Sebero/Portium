package com.michaelsebero.portium.world;

import com.michaelsebero.portium.PortiumConfig;
import com.michaelsebero.portium.mixin.accessor.DerivedWorldInfoAccessor;
import net.minecraft.world.World;
import net.minecraft.world.storage.DerivedWorldInfo;
import net.minecraft.world.storage.WorldInfo;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;

/**
 * A world's generation, each including the one before:
 * <ul>
 * <li>{@code 1.12.2}: 1.12's own.</li>
 * <li>{@code 1.13.2}: Portium's 1.13 terrain (ocean variants, coral, kelp, icebergs, underwater caves, shipwrecks,
 * ruins, buried treasure, uncarved pumpkins, the Buffet world type).</li>
 * <li>{@code 1.16.5}: also what 1.14 to 1.16 added, as Portium backports it. The default for new worlds.</li>
 * <li>{@code 1.18.2}: also 1.17's mobs and (as it is ported) 1.18's caves and cliffs generation, on Extended Build
 * Height's taller world.</li>
 * </ul>
 * Other mods' generation is left alone either way. Chosen when a world is created and kept in its level.dat; a world
 * from before the choice existed is 1.13.2 if Portium (or 1.13) saved it and 1.12.2 if only 1.12 did, so its new
 * chunks match the old ones.
 */
public final class WorldGeneration {

    /** 1.20.1's: 1.18's terrain with 1.19 and 1.20's biomes (mangrove swamps, cherry groves). */
    public static final String V1_20 = "1.20.1";
    public static final String V1_18 = "1.18.2";
    public static final String V1_16 = "1.16.5";
    public static final String MODERN = "1.13.2";
    public static final String LEGACY = "1.12.2";
    /** Oldest first (for "at least" comparisons). */
    private static final List<String> VERSIONS = Arrays.asList(LEGACY, MODERN, V1_16, V1_18, V1_20);
    /** The choices as offered (Create World screen, config): newest first. */
    public static final List<String> CHOICES = Arrays.asList(V1_20, V1_18, V1_16, MODERN, LEGACY);
    public static final String TAG = "PortiumGeneration";

    /** The world whose biome source or chunk generator is being built, for hooks that aren't told. */
    private static final ThreadLocal<WorldInfo> BUILDING = new ThreadLocal<>();

    public static boolean isModern(World world) {
        return isModern(world.getWorldInfo());
    }

    /** At least 1.13.2's generation. */
    public static boolean isModern(WorldInfo info) {
        return isAtLeast(info, MODERN);
    }

    /** 1.16.5's generation. */
    public static boolean is116(World world) {
        return isAtLeast(world.getWorldInfo(), V1_16);
    }

    /** 1.20.1's generation. */
    public static boolean is120(World world) {
        return isAtLeast(world.getWorldInfo(), V1_20);
    }

    /** 1.18.2's generation (or 1.20.1's, which builds on it). */
    public static boolean is118(World world) {
        return isAtLeast(world.getWorldInfo(), V1_18);
    }

    public static boolean isAtLeast(WorldInfo info, String version) {
        return isAtLeast(of(info), version);
    }

    /** The world's generation, one of the versions. */
    public static String of(WorldInfo info) {
        if (info instanceof DerivedWorldInfo) info = ((DerivedWorldInfoAccessor) info).portium$getDelegate();
        return resolve(((IWorldGeneration) info).portium$getGeneration());
    }

    private static boolean isAtLeast(String generation, String version) {
        return VERSIONS.indexOf(generation) >= VERSIONS.indexOf(version);
    }

    /** The generation of the world being set up, for biome layers and map generators built without a world at hand. */
    public static boolean isBuildingModern() {
        return isBuildingAtLeast(MODERN);
    }

    public static boolean isBuildingAtLeast(String version) {
        WorldInfo info = BUILDING.get();
        return isAtLeast(info == null ? resolve(null) : of(info), version);
    }

    /** The Create World screen's next choice: newest to oldest, then round again to the newest. */
    public static String next(String generation) {
        int index = CHOICES.indexOf(resolve(generation));
        return CHOICES.get((index + 1) % CHOICES.size());
    }

    public static void startBuilding(WorldInfo info) {
        BUILDING.set(info);
    }

    public static void stopBuilding() {
        BUILDING.remove();
    }

    /** A stored value, or the configured default for new worlds (1.20.1 unless the config names another version). */
    public static String resolve(@Nullable String generation) {
        if (VERSIONS.contains(generation)) return generation;
        // A development aid: -Dportium.dev.generation=<version> for new worlds, whatever the config says.
        String configured = System.getProperty("portium.dev.generation", PortiumConfig.worldGen.defaultGeneration);
        return VERSIONS.contains(configured) ? configured : V1_20;
    }

    private WorldGeneration() {}
}

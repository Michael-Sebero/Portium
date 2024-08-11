package com.michaelsebero.portium.mods116.host;

import com.michaelsebero.portium.modern.mc.util.registry.IRegistry;
import com.michaelsebero.portium.mods116.shim.WorldShims116;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.registry.MutableRegistry;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.DimensionType;

import java.util.Optional;

/** 1.16's dynamic registries, onto Portium's registries (see {@code WorldShims116.registries}). */
public final class WorldGlue {

    /** {@code registries.getRegistry(key)}: the dimension types (1.12's), or Portium's registry of that name. */
    public static MutableRegistry<?> registry(Object registries, RegistryKey<?> key) {
        Object registry = find(key);
        if (registry == null) throw new IllegalStateException("Missing registry: " + key);
        return (MutableRegistry<?>) registry;
    }

    /** {@code registries.func_230521_a_(key)}: the same, if there's one. */
    public static Optional<MutableRegistry<?>> optionalRegistry(Object registries, RegistryKey<?> key) {
        return Optional.ofNullable((MutableRegistry<?>) find(key));
    }

    private static Object find(RegistryKey<?> key) {
        if (key == Registry.field_239698_ad_) return WorldShims116.dimensionTypes();
        Object found = IRegistry.REGISTRY.getNullable(key.func_240901_a_());
        // World generation's (worldgen/template_pool: Waystones adds its waystone to villages' pools; 1.12's villages
        // aren't built from pools, so it's kept and unused).
        if (found == null) found = com.michaelsebero.portium.modern.mc.util.registry.WorldGenRegistries.ROOT.getNullable(key.func_240901_a_());
        return found;
    }

    /** 1.16's {@code world.getDimensionKey()}: the key named as 1.12's dimension type (the same keys 1.16's own constants are). */
    public static RegistryKey<net.minecraft.world.World> dimensionKey(net.minecraft.world.World world) {
        return RegistryKey.func_240903_a_(net.minecraft.util.registry.Registry.field_239699_ae_,
                new net.minecraft.util.ResourceLocation(com.michaelsebero.portium.mods116.shim.WorldShims116.dimensionName(world)));
    }

    /** 1.16's {@code server.getLevel(dimensionKey)}. */
    public static net.minecraft.world.server.ServerWorld world(net.minecraft.server.MinecraftServer server, RegistryKey<net.minecraft.world.World> key) {
        return (net.minecraft.world.server.ServerWorld) com.michaelsebero.portium.mods116.shim.WorldShims116.worldNamed(server, key.func_240901_a_().toString());
    }

    /** 1.16's {@code server.getWorldData()}: the overworld's world info (1.12's {@code WorldInfo}, which 1.16's interface is mapped to). */
    public static net.minecraft.world.storage.IServerConfiguration worldData(net.minecraft.server.MinecraftServer server) {
        return (net.minecraft.world.storage.IServerConfiguration) com.michaelsebero.portium.mods116.shim.WorldShims116.worldInfo(server);
    }

    /** 1.16's {@code biome.getCategory()}. */
    public static net.minecraft.world.biome.Biome.Category category(net.minecraft.world.biome.Biome biome) {
        try {
            return net.minecraft.world.biome.Biome.Category.valueOf(com.michaelsebero.portium.mods116.shim.WorldShims116.categoryName(biome));
        } catch (IllegalArgumentException e) {
            return net.minecraft.world.biome.Biome.Category.NONE;
        }
    }

    /** Forge 1.16's {@code serverChunkProvider.chunkManager}: none here (see ChunkProviderShims116.trackingPlayers). */
    @javax.annotation.Nullable
    public static net.minecraft.world.server.ChunkManager chunkManager(Object provider) {
        com.michaelsebero.portium.mods116.shim.ChunkProviderShims116.rememberProvider(provider);
        return null;
    }

    private WorldGlue() {}

    /** {@code DimensionType.OVERWORLD} and the others: the keys of the dimension types 1.16 names (a mod compares them with a world's). */
    public static RegistryKey<DimensionType> overworldTypeKey() {
        return RegistryKey.func_240903_a_(Registry.field_239698_ad_, new net.minecraft.util.ResourceLocation("overworld"));
    }

    public static RegistryKey<DimensionType> netherTypeKey() {
        return RegistryKey.func_240903_a_(Registry.field_239698_ad_, new net.minecraft.util.ResourceLocation("the_nether"));
    }

    public static RegistryKey<DimensionType> endTypeKey() {
        return RegistryKey.func_240903_a_(Registry.field_239698_ad_, new net.minecraft.util.ResourceLocation("the_end"));
    }

    /** Forge 1.16's {@code BiomeEntry.getKey()}: the key of the biome 1.12's entry holds, by its registry name. */
    @javax.annotation.Nullable
    public static RegistryKey<?> biomeEntryKey(Object entry) {
        try {
            Object biome = entry.getClass().getField("biome").get(entry);
            Object name = biome == null ? null : biome.getClass().getMethod("getRegistryName").invoke(biome);
            if (!(name instanceof net.minecraft.util.ResourceLocation)) return null;
            return RegistryKey.func_240903_a_(net.minecraft.util.registry.Registry.field_239720_u_, (net.minecraft.util.ResourceLocation) name);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}

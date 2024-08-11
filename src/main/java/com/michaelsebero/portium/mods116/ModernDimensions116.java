package com.michaelsebero.portium.mods116;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Biomes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 1.16 mods' data-pack dimensions ({@code data/<ns>/dimension/<name>.json}, with its type from
 * {@code data/<ns>/dimension_type/}) as 1.12 dimensions: a {@link DimensionType} and a dimension of Portium's
 * {@link DataPackWorldProvider116}, which answers 1.16's dimension type properties and makes the generator. 1.16 reads
 * them from the server's data packs as a world loads; 1.12 must know a dimension before any world loads (and the client
 * must know it too), so they are read from the mod jars at start, on both sides. Generators: {@code minecraft:flat}
 * (layers and one biome, {@link FlatGenerator116}); {@code minecraft:noise} by its settings onto 1.12's overworld,
 * Nether or End generator. A biome a dimension names that only a data pack defines ({@code worldgen/biome}) becomes a
 * plain 1.12 biome ({@link DataPackBiome116}). 1.16 keeps every dimension loaded: these are kept loaded too, and
 * loaded when asked for by name ({@link #world}).
 */
public final class ModernDimensions116 {

    private static final Logger LOGGER = LogManager.getLogger("Portium/1.16.5");
    private static final Pattern DATA = Pattern.compile("data/([a-z0-9_.-]+)/(dimension|dimension_type|worldgen/biome)/([a-z0-9_./-]+)\\.json");
    /** Where the dimension ids start (out of the way of 1.12 mods' usual ones); a name's id is stable for a set of mods. */
    private static final int FIRST_ID = 1160;
    private static final int ID_SPAN = 8000;

    /** A dimension's type and generator, as its JSON gives them. */
    public static final class Spec {
        public final ResourceLocation name;
        public int id;
        @Nullable
        public DimensionType type;
        public boolean hasSkylight = true, hasCeiling, ultrawarm, natural = true, bedWorks = true, piglinSafe, respawnAnchorWorks, hasRaids = true;
        public float ambientLight;
        public long fixedTime = -1;
        public int logicalHeight = 256;
        public double coordinateScale = 1.0D;
        /** {@code minecraft:overworld}, {@code minecraft:the_nether} or {@code minecraft:the_end}. */
        public String effects = "minecraft:overworld";
        /** {@code minecraft:flat}, {@code minecraft:noise}, ... */
        public String generator = "";
        /** Noise settings' name ({@code minecraft:overworld}, {@code minecraft:nether}, ...). */
        public String noiseSettings = "minecraft:overworld";
        /** The one biome (a flat world's, or a noise world's fixed biome source), or null. */
        @Nullable
        public ResourceLocation biome;
        /** A flat world's layers, bottom first: block name and height. */
        public final List<Object[]> layers = new ArrayList<>();
        /** A flat world's structures by name: spacing, separation, salt. */
        public final Map<ResourceLocation, int[]> structures = new LinkedHashMap<>();

        Spec(ResourceLocation name) {
            this.name = name;
        }

        /** A flat world's layers by height (null where nothing is), resolved to 1.12 states. */
        public IBlockState[] layerStates() {
            List<IBlockState> states = new ArrayList<>();
            for (Object[] layer : this.layers) {
                IBlockState state = com.michaelsebero.portium.compat.LegacyBlockStates.convert((String) layer[0], Collections.emptyMap());
                for (int i = 0; i < (Integer) layer[1] && states.size() < 256; i++) states.add(state);
            }
            return states.toArray(new IBlockState[0]);
        }

        public Biome biome(Biome fallback) {
            Biome found = this.biome == null ? null : ForgeRegistries.BIOMES.getValue(this.biome);
            return found != null ? found : fallback;
        }

        @Override
        public String toString() {
            return this.name + " (dimension " + this.id + ", " + this.generator + ")";
        }
    }

    private static final Map<ResourceLocation, Spec> BY_NAME = new LinkedHashMap<>();
    private static final Map<Integer, Spec> BY_ID = new HashMap<>();
    /** Biomes only data packs define, that a dimension names: their JSON. */
    private static final Map<ResourceLocation, JsonObject> BIOMES = new LinkedHashMap<>();
    private static boolean registered;

    /** Reads the jars' dimensions (later jars win, as later data packs do); the biomes they need register with 1.12's. */
    static void read(List<File> jars) {
        Map<ResourceLocation, JsonObject> dimensions = new LinkedHashMap<>();
        Map<ResourceLocation, JsonObject> types = new HashMap<>();
        Map<ResourceLocation, JsonObject> biomes = new HashMap<>();
        for (File jar : jars) {
            try (ZipFile zip = new ZipFile(jar)) {
                for (Enumeration<? extends ZipEntry> entries = zip.entries(); entries.hasMoreElements(); ) {
                    ZipEntry entry = entries.nextElement();
                    Matcher matcher = DATA.matcher(entry.getName());
                    if (!matcher.matches()) continue;
                    ResourceLocation id = new ResourceLocation(matcher.group(1), matcher.group(3));
                    JsonObject json;
                    try (Reader reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                        json = new JsonParser().parse(reader).getAsJsonObject();
                    } catch (RuntimeException e) {
                        LOGGER.warn("Couldn't read {} in {}: {}", entry.getName(), jar.getName(), e.toString());
                        continue;
                    }
                    switch (matcher.group(2)) {
                        case "dimension": dimensions.put(id, json); break;
                        case "dimension_type": types.put(id, json); break;
                        default: biomes.put(id, json);
                    }
                }
            } catch (IOException e) {
                LOGGER.warn("Couldn't read the data of {}: {}", jar.getName(), e.toString());
            }
        }
        for (Map.Entry<ResourceLocation, JsonObject> entry : dimensions.entrySet()) {
            ResourceLocation name = entry.getKey();
            if ("minecraft".equals(name.getNamespace())) {
                // A mod's replacement for one of vanilla's dimensions: 1.12 makes its own.
                LOGGER.info("1.16 data-pack dimension {} replaces a vanilla one; 1.12's own is kept", name);
                continue;
            }
            try {
                Spec spec = spec(name, entry.getValue(), types);
                BY_NAME.put(name, spec);
                if (spec.biome != null && biomes.containsKey(spec.biome)) BIOMES.put(spec.biome, biomes.get(spec.biome));
            } catch (RuntimeException e) {
                ModernFailures.add("1.16 data-pack dimension " + name + " couldn't be read, so it doesn't exist", e);
            }
        }
        if (!BY_NAME.isEmpty()) MinecraftForge.EVENT_BUS.register(ModernDimensions116.class);
    }

    private static Spec spec(ResourceLocation name, JsonObject json, Map<ResourceLocation, JsonObject> types) {
        Spec spec = new Spec(name);
        JsonElement type = json.get("type");
        if (type != null && type.isJsonObject()) {
            properties(spec, type.getAsJsonObject());
        } else if (type != null) {
            ResourceLocation typeName = new ResourceLocation(type.getAsString());
            JsonObject found = types.get(typeName);
            if (found != null) properties(spec, found);
            else vanillaProperties(spec, typeName.getPath());
        }
        JsonObject generator = json.has("generator") ? json.getAsJsonObject("generator") : new JsonObject();
        spec.generator = string(generator, "type", "");
        if (!spec.generator.contains(":")) spec.generator = "minecraft:" + spec.generator;
        if ("minecraft:flat".equals(spec.generator)) {
            JsonObject settings = generator.has("settings") ? generator.getAsJsonObject("settings") : new JsonObject();
            if (settings.has("layers")) {
                for (JsonElement layer : settings.getAsJsonArray("layers")) {
                    JsonObject each = layer.getAsJsonObject();
                    spec.layers.add(new Object[] {string(each, "block", "minecraft:air"), each.has("height") ? each.get("height").getAsInt() : 1});
                }
            }
            if (settings.has("biome")) spec.biome = new ResourceLocation(settings.get("biome").getAsString());
            JsonObject structures = settings.has("structures") ? settings.getAsJsonObject("structures") : null;
            if (structures != null && structures.has("structures")) {
                for (Map.Entry<String, JsonElement> each : structures.getAsJsonObject("structures").entrySet()) {
                    JsonObject config = each.getValue().getAsJsonObject();
                    spec.structures.put(new ResourceLocation(each.getKey()), new int[] {config.get("spacing").getAsInt(),
                            config.get("separation").getAsInt(), config.get("salt").getAsInt()});
                }
            }
        } else if ("minecraft:noise".equals(spec.generator)) {
            JsonElement settings = generator.get("settings");
            if (settings != null && settings.isJsonPrimitive()) spec.noiseSettings = settings.getAsString();
            else if (settings != null) spec.noiseSettings = "custom";
            JsonObject source = generator.has("biome_source") ? generator.getAsJsonObject("biome_source") : null;
            if (source != null && "minecraft:fixed".equals(string(source, "type", "")) && source.has("biome")) {
                spec.biome = new ResourceLocation(source.get("biome").getAsString());
            }
        }
        return spec;
    }

    private static void properties(Spec spec, JsonObject type) {
        spec.hasSkylight = bool(type, "has_skylight", true);
        spec.hasCeiling = bool(type, "has_ceiling", false);
        spec.ultrawarm = bool(type, "ultrawarm", false);
        spec.natural = bool(type, "natural", true);
        spec.bedWorks = bool(type, "bed_works", true);
        spec.piglinSafe = bool(type, "piglin_safe", false);
        spec.respawnAnchorWorks = bool(type, "respawn_anchor_works", false);
        spec.hasRaids = bool(type, "has_raids", true);
        spec.ambientLight = type.has("ambient_light") ? type.get("ambient_light").getAsFloat() : 0.0F;
        spec.fixedTime = type.has("fixed_time") ? type.get("fixed_time").getAsLong() : -1L;
        spec.logicalHeight = type.has("logical_height") ? type.get("logical_height").getAsInt() : 256;
        spec.coordinateScale = type.has("coordinate_scale") ? type.get("coordinate_scale").getAsDouble() : 1.0D;
        spec.effects = string(type, "effects", "minecraft:overworld");
        if (!spec.effects.contains(":")) spec.effects = "minecraft:" + spec.effects;
    }

    /** A dimension whose type is one of vanilla's, by name. */
    private static void vanillaProperties(Spec spec, String type) {
        if (type.equals("the_nether")) {
            spec.hasSkylight = false;
            spec.hasCeiling = true;
            spec.ultrawarm = true;
            spec.natural = false;
            spec.bedWorks = false;
            spec.piglinSafe = true;
            spec.respawnAnchorWorks = true;
            spec.hasRaids = false;
            spec.ambientLight = 0.1F;
            spec.fixedTime = 18000L;
            spec.logicalHeight = 128;
            spec.coordinateScale = 8.0D;
            spec.effects = "minecraft:the_nether";
        } else if (type.equals("the_end")) {
            spec.hasSkylight = false;
            spec.natural = false;
            spec.bedWorks = false;
            spec.fixedTime = 6000L;
            spec.effects = "minecraft:the_end";
        } else if (type.equals("overworld_caves")) {
            spec.hasCeiling = true;
        }
    }

    private static boolean bool(JsonObject json, String key, boolean otherwise) {
        return json.has(key) ? json.get(key).getAsBoolean() : otherwise;
    }

    private static String string(JsonObject json, String key, String otherwise) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : otherwise;
    }

    /** The biomes only data packs define, as 1.12 biomes, after every mod registered its own (code beats data). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerBiomes(RegistryEvent.Register<Biome> event) {
        for (Map.Entry<ResourceLocation, JsonObject> entry : BIOMES.entrySet()) {
            if (ForgeRegistries.BIOMES.containsKey(entry.getKey())) continue;
            try {
                Biome biome = new DataPackBiome116(entry.getKey(), entry.getValue());
                event.getRegistry().register(biome);
                BiomeDictionary.addTypes(biome, DataPackBiome116.types(entry.getValue()));
                LOGGER.info("1.16 data-pack biome {} registered as a 1.12 biome", entry.getKey());
            } catch (RuntimeException e) {
                ModernFailures.add("1.16 data-pack biome " + entry.getKey() + " couldn't be made", e);
            }
        }
    }

    /**
     * Registers the dimensions with 1.12 (after other mods registered theirs, whose ids are fixed). An id comes from the
     * dimension's name, moved on past ids that are taken.
     */
    static void register() {
        if (registered) return;
        registered = true;
        for (Spec spec : BY_NAME.values()) {
            try {
                int id = FIRST_ID + Math.floorMod(spec.name.toString().hashCode(), ID_SPAN);
                while (DimensionManager.isDimensionRegistered(id) || typeWithId(id) || BY_ID.containsKey(id)) id++;
                spec.id = id;
                BY_ID.put(id, spec);
                spec.type = DimensionType.register(spec.name.toString(), "_" + spec.name.getNamespace() + "_" + spec.name.getPath().replace('/', '_'), id,
                        DataPackWorldProvider116.class, false);
                DimensionManager.registerDimension(id, spec.type);
                // 1.16's dimensions are always loaded; their chunks still unload (spawn chunks aren't kept).
                DimensionManager.keepDimensionLoaded(id, true);
                LOGGER.info("1.16 data-pack dimension {} is dimension {} ({})", spec.name, id, spec.generator);
                // Not listed in the generator's 1.16 structure settings either: a mod searching for one there would
                // otherwise load chunk after chunk finding none (Wither Storm searches 100 regions around).
                if (!spec.structures.isEmpty()) LOGGER.warn("1.16 data-pack dimension {}: its structures {} aren't generated (Portium can't place 1.16 mods' structures yet)",
                        spec.name, spec.structures.keySet());
            } catch (RuntimeException e) {
                BY_ID.remove(spec.id);
                spec.type = null;
                ModernFailures.add("1.16 data-pack dimension " + spec.name + " couldn't be registered, so it doesn't exist", e);
            }
        }
        for (ResourceLocation name : BIOMES.keySet()) {
            Biome biome = ForgeRegistries.BIOMES.getValue(name);
            if (biome instanceof DataPackBiome116) ((DataPackBiome116) biome).addSpawns();
        }
    }

    private static boolean typeWithId(int id) {
        for (DimensionType type : DimensionType.values()) if (type.getId() == id) return true;
        return false;
    }

    public static Collection<Spec> all() {
        return Collections.unmodifiableCollection(BY_NAME.values());
    }

    @Nullable
    public static Spec byId(int id) {
        return BY_ID.get(id);
    }

    @Nullable
    public static Spec byName(ResourceLocation name) {
        Spec spec = BY_NAME.get(name);
        return spec != null && spec.type != null ? spec : null;
    }

    @Nullable
    public static Spec of(DimensionType type) {
        Spec spec = BY_ID.get(type.getId());
        return spec != null && spec.type == type ? spec : null;
    }

    /**
     * The world of a data-pack dimension by name, loaded if it isn't (1.12 unloads, or hasn't loaded, a dimension 1.16
     * would have loaded); null if there's no such dimension, or it can't load from this thread.
     */
    @Nullable
    public static WorldServer world(MinecraftServer server, ResourceLocation name) {
        Spec spec = byName(name);
        if (spec == null) return null;
        WorldServer world = DimensionManager.getWorld(spec.id);
        if (world == null && server.isCallingFromMinecraftThread() && DimensionManager.getWorld(0) != null) {
            DimensionManager.initDimension(spec.id);
            world = DimensionManager.getWorld(spec.id);
        }
        return world;
    }

    /** The fallback biome of a dimension that names none (or one that doesn't exist). */
    static Biome fallbackBiome(Spec spec) {
        if (spec.effects.endsWith("the_nether")) return Biomes.HELL;
        if (spec.effects.endsWith("the_end")) return Biomes.SKY;
        return Biomes.PLAINS;
    }

    private ModernDimensions116() {}
}

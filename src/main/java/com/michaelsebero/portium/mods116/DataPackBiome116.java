package com.michaelsebero.portium.mods116;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/**
 * A biome a 1.16 data pack defines ({@code data/<ns>/worldgen/biome/<name>.json}) and a data-pack dimension uses, as a
 * plain 1.12 biome: its climate (temperature, downfall, precipitation), height, colours (sky, water, grass, foliage, and
 * the fog colour {@link DataPackWorldProvider116} gives) and the spawns its JSON lists. Nothing decorates it: 1.16's
 * features of a data-pack biome are configured features by name, which 1.12 can't place; what mods add to it through
 * {@code BiomeLoadingEvent} is placed as in every biome ({@code ModernWorldGen116}).
 */
public class DataPackBiome116 extends Biome {

    private final JsonObject json;
    final int fogColor;
    private final int skyColor;
    private final int grassColor;
    private final int foliageColor;

    DataPackBiome116(ResourceLocation name, JsonObject json) {
        super(properties(name, json));
        this.json = json;
        setRegistryName(name);
        JsonObject effects = json.has("effects") ? json.getAsJsonObject("effects") : new JsonObject();
        this.fogColor = color(effects, "fog_color");
        this.skyColor = color(effects, "sky_color");
        this.grassColor = color(effects, "grass_color");
        this.foliageColor = color(effects, "foliage_color");
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
    }

    private static BiomeProperties properties(ResourceLocation name, JsonObject json) {
        BiomeProperties properties = new BiomeProperties(name.getPath());
        properties.setTemperature(number(json, "temperature", 0.5F));
        properties.setRainfall(number(json, "downfall", 0.5F));
        properties.setBaseHeight(number(json, "depth", 0.1F));
        properties.setHeightVariation(number(json, "scale", 0.2F));
        String precipitation = json.has("precipitation") ? json.get("precipitation").getAsString() : "rain";
        if ("none".equals(precipitation)) properties.setRainDisabled();
        else if ("snow".equals(precipitation)) properties.setSnowEnabled();
        JsonObject effects = json.has("effects") ? json.getAsJsonObject("effects") : null;
        if (effects != null && effects.has("water_color")) properties.setWaterColor(effects.get("water_color").getAsInt());
        return properties;
    }

    private static float number(JsonObject json, String key, float otherwise) {
        return json.has(key) ? json.get(key).getAsFloat() : otherwise;
    }

    private static int color(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsInt() : -1;
    }

    /** Forge's biome types, from 1.16's category. */
    static BiomeDictionary.Type[] types(JsonObject json) {
        String category = json.has("category") ? json.get("category").getAsString() : "none";
        switch (category) {
            case "nether": return new BiomeDictionary.Type[] {BiomeDictionary.Type.NETHER, BiomeDictionary.Type.HOT, BiomeDictionary.Type.DRY};
            case "the_end": return new BiomeDictionary.Type[] {BiomeDictionary.Type.END};
            case "ocean": return new BiomeDictionary.Type[] {BiomeDictionary.Type.OCEAN, BiomeDictionary.Type.WATER};
            case "river": return new BiomeDictionary.Type[] {BiomeDictionary.Type.RIVER, BiomeDictionary.Type.WATER};
            case "beach": return new BiomeDictionary.Type[] {BiomeDictionary.Type.BEACH};
            case "swamp": return new BiomeDictionary.Type[] {BiomeDictionary.Type.SWAMP, BiomeDictionary.Type.WET};
            case "jungle": return new BiomeDictionary.Type[] {BiomeDictionary.Type.JUNGLE, BiomeDictionary.Type.HOT, BiomeDictionary.Type.WET};
            case "mesa": return new BiomeDictionary.Type[] {BiomeDictionary.Type.MESA, BiomeDictionary.Type.SANDY};
            case "savanna": return new BiomeDictionary.Type[] {BiomeDictionary.Type.SAVANNA, BiomeDictionary.Type.HOT};
            case "desert": return new BiomeDictionary.Type[] {BiomeDictionary.Type.SANDY, BiomeDictionary.Type.HOT, BiomeDictionary.Type.DRY};
            case "taiga": return new BiomeDictionary.Type[] {BiomeDictionary.Type.CONIFEROUS, BiomeDictionary.Type.COLD};
            case "icy": return new BiomeDictionary.Type[] {BiomeDictionary.Type.SNOWY, BiomeDictionary.Type.COLD};
            case "extreme_hills": return new BiomeDictionary.Type[] {BiomeDictionary.Type.MOUNTAIN, BiomeDictionary.Type.HILLS};
            case "forest": return new BiomeDictionary.Type[] {BiomeDictionary.Type.FOREST};
            case "plains": return new BiomeDictionary.Type[] {BiomeDictionary.Type.PLAINS};
            case "mushroom": return new BiomeDictionary.Type[] {BiomeDictionary.Type.MUSHROOM};
            default: return new BiomeDictionary.Type[] {BiomeDictionary.Type.VOID};
        }
    }

    /** The spawns the JSON lists, once entities are registered (after biomes). */
    @SuppressWarnings("unchecked")
    void addSpawns() {
        if (!this.json.has("spawners")) return;
        for (java.util.Map.Entry<String, JsonElement> group : this.json.getAsJsonObject("spawners").entrySet()) {
            EnumCreatureType type;
            switch (group.getKey()) {
                case "monster": type = EnumCreatureType.MONSTER; break;
                case "creature": type = EnumCreatureType.CREATURE; break;
                case "ambient": type = EnumCreatureType.AMBIENT; break;
                case "water_creature": case "water_ambient": type = EnumCreatureType.WATER_CREATURE; break;
                default: continue;
            }
            for (JsonElement each : group.getValue().getAsJsonArray()) {
                JsonObject spawner = each.getAsJsonObject();
                Class<? extends Entity> entity = EntityList.getClass(new ResourceLocation(spawner.get("type").getAsString()));
                if (entity == null || !EntityLiving.class.isAssignableFrom(entity)) continue;
                getSpawnableList(type).add(new SpawnListEntry((Class<? extends EntityLiving>) entity, spawner.get("weight").getAsInt(),
                        spawner.get("minCount").getAsInt(), spawner.get("maxCount").getAsInt()));
            }
        }
    }

    @Override
    public void decorate(World world, Random random, BlockPos pos) {}

    @Override
    @SideOnly(Side.CLIENT)
    public int getSkyColorByTemp(float temperature) {
        return this.skyColor >= 0 ? this.skyColor : super.getSkyColorByTemp(temperature);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getGrassColorAtPos(BlockPos pos) {
        return this.grassColor >= 0 ? getModdedBiomeGrassColor(this.grassColor) : super.getGrassColorAtPos(pos);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getFoliageColorAtPos(BlockPos pos) {
        return this.foliageColor >= 0 ? getModdedBiomeFoliageColor(this.foliageColor) : super.getFoliageColorAtPos(pos);
    }
}

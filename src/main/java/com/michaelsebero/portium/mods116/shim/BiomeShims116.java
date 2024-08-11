package com.michaelsebero.portium.mods116.shim;

import net.minecraft.world.biome.Biome;

/**
 * 1.16's vanilla biome factories ({@code BiomeMaker}), which mods call to get a base biome of their own (Ars Nouveau
 * starts its Archwood forests from the void biome and adds features through {@code BiomeLoadingEvent}). Minecraft 1.16's
 * biome class is 1.12's here, so the factories' own result (a 1.16 biome) isn't one; these give a plain 1.12 biome, to
 * be registered under the mod's name. It has no features or spawns of its own.
 */
public final class BiomeShims116 {

    /** One of {@code BiomeMaker}'s biomes without arguments: a plain biome. */
    public static Biome plain() {
        return new Biome(new Biome.BiomeProperties("portium_plain").setTemperature(0.5F).setRainfall(0.5F)) {};
    }

    /** Forge 1.16's {@code BiomeDictionary.Type.PLATEAU}, made by name. */
    public static net.minecraftforge.common.BiomeDictionary.Type plateau() {
        return net.minecraftforge.common.BiomeDictionary.Type.getType("PLATEAU");
    }

    /** Forge 1.16's {@code BiomeDictionary.Type.MODIFIED}, made by name. */
    public static net.minecraftforge.common.BiomeDictionary.Type modified() {
        return net.minecraftforge.common.BiomeDictionary.Type.getType("MODIFIED");
    }

    /** Forge 1.16's {@code BiomeDictionary.Type.OVERWORLD}, which 1.12's list lacks: made like any other type. */
    public static net.minecraftforge.common.BiomeDictionary.Type overworld() {
        return net.minecraftforge.common.BiomeDictionary.Type.getType("OVERWORLD");
    }

    /**
     * Forge 1.16's {@code BiomeDictionary.addTypes(key, types...)}: the types of the biome registered under the key's
     * name (1.16 names biomes by key; 1.12's dictionary by biome). Nothing is done for a biome that isn't registered.
     */
    public static void addTypes(Object key, net.minecraftforge.common.BiomeDictionary.Type[] types) {
        try {
            Object location = key.getClass().getMethod("func_240901_a_").invoke(key);
            Biome biome = net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.getValue((net.minecraft.util.ResourceLocation) location);
            if (biome != null) net.minecraftforge.common.BiomeDictionary.addTypes(biome, types);
        } catch (ReflectiveOperationException | RuntimeException e) {
            com.michaelsebero.portium.Portium.LOGGER.warn("Couldn't add biome dictionary types for {}", key, e);
        }
    }

    /**
     * Forge 1.16's {@code new BiomeManager.BiomeEntry(key, weight)}: 1.12's entry of the biome registered under the key's name
     * (made as the key is read, so the biome must be registered already, as it is when mods add theirs).
     */
    public static net.minecraftforge.common.BiomeManager.BiomeEntry biomeEntry(Object key, int weight) {
        try {
            Object location = key.getClass().getMethod("func_240901_a_").invoke(key);
            Biome biome = net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.getValue((net.minecraft.util.ResourceLocation) location);
            if (biome != null) return new net.minecraftforge.common.BiomeManager.BiomeEntry(biome, weight);
            throw new IllegalStateException("No biome is registered as " + location);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Couldn't read the biome key " + key, e);
        }
    }

    /** Forge 1.16's {@code BiomeManager.addBiome(type, entry)}, which says whether it was added (1.12's has no answer). */
    public static boolean addBiome(net.minecraftforge.common.BiomeManager.BiomeType type, net.minecraftforge.common.BiomeManager.BiomeEntry entry) {
        net.minecraftforge.common.BiomeManager.addBiome(type, entry);
        return true;
    }

    private BiomeShims116() {}

    /** 1.16's {@code biome.getTemperature(pos)} ({@code func_225486_c}): 1.12's, which also drops with the height. */
    public static float temperature(net.minecraft.world.biome.Biome biome, net.minecraft.util.math.BlockPos pos) {
        return biome.getTemperature(pos);
    }

    /**
     * 1.16's {@code Biome.Builder.build()}: a 1.12 biome with the builder's climate (temperature, downfall, rain or snow),
     * terrain height (depth and scale are 1.12's base height and variation), colours (water, sky, grass and foliage
     * overrides) and its surface builder's top and filler blocks where those are 1.12 block states. 1.16's features and
     * spawns aren't carried over: it decorates and spawns as a plain 1.12 biome does.
     */
    public static Biome build(Object builder) {
        String rain = String.valueOf(read(builder, "field_205423_b"));
        float temperature = number(read(builder, "field_205427_f"), 0.5F);
        // 1.12 refuses temperatures between 0.1 and 0.2 (snow would flicker on and off).
        if (temperature > 0.1F && temperature < 0.2F) temperature = 0.2F;
        Biome.BiomeProperties properties = new Biome.BiomeProperties("biome")
                .setTemperature(temperature)
                .setRainfall(number(read(builder, "field_205428_g"), 0.5F))
                .setBaseHeight(number(read(builder, "field_205425_d"), 0.1F))
                .setHeightVariation(number(read(builder, "field_205426_e"), 0.2F));
        if ("NONE".equals(rain)) properties.setRainDisabled();
        if ("SNOW".equals(rain)) properties.setSnowEnabled();
        Object ambience = read(builder, "field_235096_j_");
        final int water = ambience == null ? -1 : (int) number(read(ambience, "field_235206_c_"), -1);
        if (water != -1) properties.setWaterColor(water);
        final int sky = ambience == null ? -1 : (int) number(read(ambience, "field_242523_e"), -1);
        final Integer foliage = ambience == null ? null : optionalInt(read(ambience, "field_242524_f"));
        final Integer grass = ambience == null ? null : optionalInt(read(ambience, "field_242525_g"));
        Biome biome = new Biome(properties) {
            @Override
            public int getSkyColorByTemp(float currentTemperature) {
                return sky != -1 ? sky : super.getSkyColorByTemp(currentTemperature);
            }

            @Override
            public int getGrassColorAtPos(net.minecraft.util.math.BlockPos pos) {
                return grass != null ? grass : super.getGrassColorAtPos(pos);
            }

            @Override
            public int getFoliageColorAtPos(net.minecraft.util.math.BlockPos pos) {
                return foliage != null ? foliage : super.getFoliageColorAtPos(pos);
            }
        };
        surface(biome, read(builder, "field_242454_j"));
        return biome;
    }

    /** The top and filler blocks of the generation settings' surface builder, where its config gives 1.12 states. */
    private static void surface(Biome biome, @javax.annotation.Nullable Object settings) {
        if (settings == null) return;
        try {
            for (Class<?> type = settings.getClass(); type != null; type = type.getSuperclass()) {
                for (java.lang.reflect.Field field : type.getDeclaredFields()) {
                    if (field.getType() != java.util.function.Supplier.class || java.lang.reflect.Modifier.isStatic(field.getModifiers())) continue;
                    field.setAccessible(true);
                    Object configured = ((java.util.function.Supplier<?>) field.get(settings)).get();
                    Object config = configured.getClass().getMethod("func_215452_a").invoke(configured);
                    Object top = config.getClass().getMethod("func_204108_a").invoke(config);
                    Object under = config.getClass().getMethod("func_204109_b").invoke(config);
                    if (top instanceof net.minecraft.block.state.IBlockState) biome.topBlock = (net.minecraft.block.state.IBlockState) top;
                    if (under instanceof net.minecraft.block.state.IBlockState) biome.fillerBlock = (net.minecraft.block.state.IBlockState) under;
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // Grass and dirt, as any 1.12 biome.
        }
    }

    @javax.annotation.Nullable
    private static Object read(Object owner, String name) {
        try {
            java.lang.reflect.Field field = owner.getClass().getField(name);
            return field.get(owner);
        } catch (ReflectiveOperationException | RuntimeException e) {
            try {
                java.lang.reflect.Field field = owner.getClass().getDeclaredField(name);
                field.setAccessible(true);
                return field.get(owner);
            } catch (ReflectiveOperationException | RuntimeException again) {
                return null;
            }
        }
    }

    private static float number(@javax.annotation.Nullable Object value, float fallback) {
        return value instanceof Number ? ((Number) value).floatValue() : fallback;
    }

    @javax.annotation.Nullable
    private static Integer optionalInt(@javax.annotation.Nullable Object value) {
        if (value instanceof java.util.Optional && ((java.util.Optional<?>) value).isPresent()) {
            Object inside = ((java.util.Optional<?>) value).get();
            return inside instanceof Integer ? (Integer) inside : null;
        }
        return null;
    }
}

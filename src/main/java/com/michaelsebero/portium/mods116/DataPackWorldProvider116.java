package com.michaelsebero.portium.mods116;

import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.DimensionType;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProviderSingle;
import net.minecraft.world.gen.ChunkGeneratorEnd;
import net.minecraft.world.gen.ChunkGeneratorHell;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The world provider of a 1.16 mod's data-pack dimension (see {@link ModernDimensions116}): 1.16's dimension type
 * properties as 1.12 asks a provider for them. {@code has_skylight}, {@code ultrawarm} (water evaporates),
 * {@code ambient_light} (the light table, as 1.16 lerps it), {@code fixed_time} (the sky's angle), {@code natural}
 * (a surface world: compasses, clocks, the sky), {@code logical_height}, {@code coordinate_scale}, {@code bed_works}
 * (beds sleep or explode; players respawn in their spawn dimension, as 1.16's do), {@code effects} (fog and sky).
 * The others ({@code has_ceiling}, {@code piglin_safe}, ...) are asked by 1.16 code through {@code WorldShims116}.
 */
public class DataPackWorldProvider116 extends WorldProvider {

    private ModernDimensions116.Spec spec;

    /** Its dimension's settings; the provider's dimension is set before 1.12 asks anything else. */
    public ModernDimensions116.Spec spec() {
        if (this.spec == null) {
            this.spec = ModernDimensions116.byId(getDimension());
            if (this.spec == null) throw new IllegalStateException("No 1.16 data-pack dimension " + getDimension());
        }
        return this.spec;
    }

    @Override
    protected void init() {
        ModernDimensions116.Spec spec = spec();
        this.hasSkyLight = spec.hasSkylight;
        this.doesWaterVaporize = spec.ultrawarm;
        this.nether = false;
        if ("minecraft:flat".equals(spec.generator) || spec.biome != null) {
            this.biomeProvider = new BiomeProviderSingle(spec.biome(ModernDimensions116.fallbackBiome(spec)));
        } else if (spec.noiseSettings.endsWith("nether")) {
            this.biomeProvider = new BiomeProviderSingle(Biomes.HELL);
        } else if (spec.noiseSettings.endsWith("end")) {
            this.biomeProvider = new BiomeProviderSingle(Biomes.SKY);
        } else {
            this.biomeProvider = this.world.getWorldInfo().getTerrainType().getBiomeProvider(this.world);
        }
    }

    /** 1.16's: the light level's brightness, lifted by the ambient light. */
    @Override
    protected void generateLightBrightnessTable() {
        float ambient = spec().ambientLight;
        for (int i = 0; i <= 15; ++i) {
            float f = i / 15.0F;
            float curve = f / (4.0F - 3.0F * f);
            this.lightBrightnessTable[i] = ambient + curve * (1.0F - ambient);
        }
    }

    @Override
    public IChunkGenerator createChunkGenerator() {
        ModernDimensions116.Spec spec = spec();
        if ("minecraft:flat".equals(spec.generator)) {
            return new FlatGenerator116(this.world, spec.layerStates(), spec.biome(ModernDimensions116.fallbackBiome(spec)));
        }
        if ("minecraft:noise".equals(spec.generator)) {
            if (spec.noiseSettings.endsWith("nether")) return new ChunkGeneratorHell(this.world, this.world.getWorldInfo().isMapFeaturesEnabled(), this.world.getSeed());
            if (spec.noiseSettings.endsWith("end")) {
                return new ChunkGeneratorEnd(this.world, this.world.getWorldInfo().isMapFeaturesEnabled(), this.world.getSeed(), new BlockPos(100, 50, 0));
            }
            return this.world.getWorldInfo().getTerrainType().getChunkGenerator(this.world, null);
        }
        // Other generators (debug, a mod's own): an empty world, so the dimension at least exists.
        return new FlatGenerator116(this.world, new net.minecraft.block.state.IBlockState[0], spec.biome(ModernDimensions116.fallbackBiome(spec)));
    }

    @Override
    public DimensionType getDimensionType() {
        return spec().type;
    }

    @Override
    public float calculateCelestialAngle(long worldTime, float partialTicks) {
        long fixed = spec().fixedTime;
        return super.calculateCelestialAngle(fixed >= 0 ? fixed : worldTime, fixed >= 0 ? 0.0F : partialTicks);
    }

    @Override
    public boolean isSurfaceWorld() {
        return spec().natural && "minecraft:overworld".equals(spec().effects);
    }

    @Override
    public int getActualHeight() {
        return spec().logicalHeight;
    }

    @Override
    public double getMovementFactor() {
        return spec().coordinateScale;
    }

    /** Never: 1.16 respawns players at their spawn point, not where they died (beds are {@link #canSleepAt}'s). */
    @Override
    public boolean canRespawnHere() {
        return false;
    }

    @Override
    public WorldSleepResult canSleepAt(net.minecraft.entity.player.EntityPlayer player, BlockPos pos) {
        return spec().bedWorks ? WorldSleepResult.ALLOW : WorldSleepResult.BED_EXPLODES;
    }

    @Override
    public boolean canDoRainSnowIce(net.minecraft.world.chunk.Chunk chunk) {
        return spec().hasSkylight && super.canDoRainSnowIce(chunk);
    }

    @Override
    public boolean canDoLightning(net.minecraft.world.chunk.Chunk chunk) {
        return spec().hasSkylight && super.canDoLightning(chunk);
    }

    @Override
    public int getAverageGroundLevel() {
        return "minecraft:flat".equals(spec().generator) ? Math.max(1, spec().layerStates().length) : super.getAverageGroundLevel();
    }

    @Override
    public boolean canCoordinateBeSpawn(int x, int z) {
        return "minecraft:flat".equals(spec().generator) || super.canCoordinateBeSpawn(x, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean doesXZShowFog(int x, int z) {
        return "minecraft:the_nether".equals(spec().effects);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isSkyColored() {
        return "minecraft:overworld".equals(spec().effects);
    }

    /** The Nether's effects: the biome's fog colour, as 1.16 gives it (the data-pack biome's own), else the Nether's. */
    @Override
    @SideOnly(Side.CLIENT)
    public Vec3d getFogColor(float celestialAngle, float partialTicks) {
        String effects = spec().effects;
        if ("minecraft:overworld".equals(effects)) return super.getFogColor(celestialAngle, partialTicks);
        Biome biome = this.biomeProvider == null ? null : this.biomeProvider.getBiome(BlockPos.ORIGIN);
        if (biome instanceof DataPackBiome116 && ((DataPackBiome116) biome).fogColor >= 0) {
            int color = ((DataPackBiome116) biome).fogColor;
            return new Vec3d((color >> 16 & 255) / 255.0D, (color >> 8 & 255) / 255.0D, (color & 255) / 255.0D);
        }
        return "minecraft:the_end".equals(effects) ? new Vec3d(0.627D * 0.15D, 0.502D * 0.15D, 0.627D * 0.15D) : new Vec3d(0.2D, 0.03D, 0.03D);
    }
}

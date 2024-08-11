package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.WorldShims107;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.util.math.BlockPos;

import java.lang.reflect.Field;
import java.util.Random;

/**
 * What a 1.7.10 mod's biomes extend: 1.12's biome made with 1.7.10's id (kept for {@link WorldShims107#biomeArray()} and registered with
 * 1.12's registry as the registry events come), whose properties its mod sets afterwards by 1.7.10's setters.
 */
public class Biome107 extends Biome {

    public final int field_76756_M;

    public Biome107(int id) {
        super(new BiomeProperties("biome" + id));
        this.field_76756_M = id;
        WorldShims107.keepBiome(id, this);
    }

    private void set(String field, Object value) {
        try {
            Field f = Biome.class.getDeclaredField(field);
            f.setAccessible(true);
            f.set(this, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Biome." + field, e);
        }
    }

    /** {@code setBiomeName(name)}. */
    public Biome func_76735_a(String name) {
        set(WorldShims107.srgOr("field_76791_y", "biomeName"), name);
        return this;
    }

    /** {@code setDisableRain()}. */
    public Biome func_76745_m() {
        set(WorldShims107.srgOr("field_76765_S", "enableRain"), false);
        return this;
    }

    /** {@code topBlock}, as 1.7.10's block. */
    public net.minecraft.block.Block portium$topBlock() {
        return this.topBlock.getBlock();
    }

    @SuppressWarnings("deprecation")
    public void portium$setTopBlock(net.minecraft.block.Block block) {
        this.topBlock = block.getDefaultState();
    }

    /** {@code fillerBlock}. */
    public net.minecraft.block.Block portium$fillerBlock() {
        return this.fillerBlock.getBlock();
    }

    public void portium$setFillerBlock(net.minecraft.block.Block block) {
        this.fillerBlock = block.getDefaultState();
    }

    /** Forge 1.7.10's {@code addFlower(block, meta, weight)}. */
    @SuppressWarnings("deprecation")
    public void addFlower(net.minecraft.block.Block block, int meta, int weight) {
        super.addFlower(block.getStateFromMeta(meta), weight);
    }

    /** {@code setTemperatureRainfall(temperature, rainfall)}. */
    public Biome func_76732_a(float temperature, float rainfall) {
        set(WorldShims107.srgOr("field_76750_F", "temperature"), temperature);
        set(WorldShims107.srgOr("field_76751_G", "rainfall"), rainfall);
        return this;
    }

    /** {@code setHeight(height)}. */
    public Biome func_150570_a(com.michaelsebero.portium.mods107.api.BiomeHeight height) {
        set(WorldShims107.srgOr("field_76748_D", "baseHeight"), height.field_150777_a);
        set(WorldShims107.srgOr("field_76749_E", "heightVariation"), height.field_150776_b);
        return this;
    }

    /** {@code setColor(colour)}. */
    public Biome func_76739_b(int colour) {
        return this;
    }

    /** {@code getBiomeGrassColor(x, y, z)} and {@code getBiomeFoliageColor(x, y, z)}. */
    public int func_150558_b(int x, int y, int z) {
        return super.getGrassColorAtPos(new BlockPos(x, y, z));
    }

    public int func_150571_c(int x, int y, int z) {
        return super.getFoliageColorAtPos(new BlockPos(x, y, z));
    }

    @Override
    public int getGrassColorAtPos(BlockPos pos) {
        return func_150558_b(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public int getFoliageColorAtPos(BlockPos pos) {
        return func_150571_c(pos.getX(), pos.getY(), pos.getZ());
    }

    /** {@code decorate(world, random, x, z)}: 1.7.10's overridable hook, called by 1.12's decorate. */
    public void func_76728_a(World world, Random random, int x, int z) {
        super.decorate(world, random, new BlockPos(x, 0, z));
    }

    @Override
    public void decorate(World world, Random random, BlockPos pos) {
        func_76728_a(world, random, pos.getX(), pos.getZ());
    }
}

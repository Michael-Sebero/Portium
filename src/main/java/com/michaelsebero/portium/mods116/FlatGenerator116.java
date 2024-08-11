package com.michaelsebero.portium.mods116;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 1.16's {@code minecraft:flat} generator of a data-pack dimension: its layers from the bottom up and its one biome.
 * Lakes, villages and the rest of 1.12's flat options aren't 1.16's to ask for here. The 1.16 structures a flat
 * dimension lists aren't generated: Portium has no 1.16 mod structures yet (see {@link ModernDimensions116#register}).
 */
public final class FlatGenerator116 implements IChunkGenerator {

    private final World world;
    private final IBlockState[] layers;
    private final Biome biome;

    FlatGenerator116(World world, IBlockState[] layers, Biome biome) {
        this.world = world;
        this.layers = layers;
        this.biome = biome;
    }

    @Override
    public Chunk generateChunk(int x, int z) {
        ChunkPrimer primer = new ChunkPrimer();
        for (int y = 0; y < this.layers.length; y++) {
            IBlockState state = this.layers[y];
            if (state == null || state.getBlock() == Blocks.AIR) continue;
            for (int i = 0; i < 16; i++) {
                for (int k = 0; k < 16; k++) primer.setBlockState(i, y, k, state);
            }
        }
        Chunk chunk = new Chunk(this.world, primer, x, z);
        byte[] biomes = chunk.getBiomeArray();
        java.util.Arrays.fill(biomes, (byte) Biome.getIdForBiome(this.biome));
        chunk.generateSkylightMap();
        return chunk;
    }

    /** Nothing of its own: 1.12 then runs the world generators (1.16 mods' features among them, see ModernWorldGen116). */
    @Override
    public void populate(int x, int z) {}

    @Override
    public boolean generateStructures(Chunk chunk, int x, int z) {
        return false;
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        return this.world.getBiome(pos).getSpawnableList(type);
    }

    @Nullable
    @Override
    public BlockPos getNearestStructurePos(World world, String name, BlockPos pos, boolean unexplored) {
        return null;
    }

    @Override
    public void recreateStructures(Chunk chunk, int x, int z) {}

    @Override
    public boolean isInsideStructure(World world, String name, BlockPos pos) {
        return false;
    }
}

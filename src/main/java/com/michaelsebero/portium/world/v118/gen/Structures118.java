package com.michaelsebero.portium.world.v118.gen;

import com.google.common.collect.Lists;
import com.michaelsebero.portium.init.PortiumBiomes;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureOceanMonument;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.gen.structure.WoodlandMansion;
import net.minecraft.world.gen.structure.WoodlandMansionPieces;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 1.12's ocean monuments and woodland mansions in an Overworld of 1.18.2 generation, placed as 1.18 places them:
 * monuments (spacing 32, separation 5) in any deep ocean with oceans and rivers 29 blocks around, raised to 1.18's
 * height (MixinStartMonument118); mansions (spacing 80, separation 20) in dark forests, on 1.18's ground (the lowest
 * of four corners, at least y 60 in 1.18's terms).
 */
public final class Structures118 {

    public static void register() {
        MapGenStructureIO.registerStructure(MansionStart.class, "PortiumMansion118");
    }

    private static List<Biome> present(Biome... biomes) {
        List<Biome> list = new ArrayList<>();
        for (Biome biome : biomes) if (biome != null && !list.contains(biome)) list.add(biome);
        return list;
    }

    /** StructureOceanMonument, with 1.18's biomes. */
    static final class Monument extends StructureOceanMonument {

        private List<Biome> deep;
        private List<Biome> surrounding;

        @Override
        protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
            if (this.deep == null) {
                this.deep = present(Biomes.DEEP_OCEAN, PortiumBiomes.DEEP_COLD_OCEAN, PortiumBiomes.DEEP_FROZEN_OCEAN, PortiumBiomes.DEEP_LUKEWARM_OCEAN,
                        PortiumBiomes.DEEP_WARM_OCEAN);
                this.surrounding = present(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.FROZEN_OCEAN, Biomes.RIVER, Biomes.FROZEN_RIVER, PortiumBiomes.COLD_OCEAN,
                        PortiumBiomes.DEEP_COLD_OCEAN, PortiumBiomes.FROZEN_OCEAN, PortiumBiomes.DEEP_FROZEN_OCEAN, PortiumBiomes.LUKEWARM_OCEAN,
                        PortiumBiomes.DEEP_LUKEWARM_OCEAN, PortiumBiomes.WARM_OCEAN, PortiumBiomes.DEEP_WARM_OCEAN);
            }
            int spacing = 32;
            int separation = 5;
            int x = chunkX < 0 ? chunkX - (spacing - 1) : chunkX;
            int z = chunkZ < 0 ? chunkZ - (spacing - 1) : chunkZ;
            int k = x / spacing;
            int l = z / spacing;
            Random random = this.world.setRandomSeed(k, l, 10387313);
            k = k * spacing + (random.nextInt(spacing - separation) + random.nextInt(spacing - separation)) / 2;
            l = l * spacing + (random.nextInt(spacing - separation) + random.nextInt(spacing - separation)) / 2;
            if (chunkX != k || chunkZ != l) return false;
            // 1.18: the biome at the chunk's middle is a deep ocean, and everything within 29 blocks is water.
            return this.world.getBiomeProvider().areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 1, this.deep)
                    && this.world.getBiomeProvider().areBiomesViable(chunkX * 16 + 8, chunkZ * 16 + 8, 29, this.surrounding);
        }
    }

    /** WoodlandMansion, on 1.18's ground. */
    static final class Mansion extends WoodlandMansion {

        private final ChunkGenerator118 generator;

        Mansion(ChunkGenerator118 generator) {
            super(null);
            this.generator = generator;
        }

        @Override
        protected StructureStart getStructureStart(int chunkX, int chunkZ) {
            return new MansionStart(this.world, this.generator, this.rand, chunkX, chunkZ);
        }
    }

    /** WoodlandMansion.Start, with heights from the 1.18 generator (and its validity saved). */
    public static final class MansionStart extends StructureStart {

        private boolean valid;

        public MansionStart() {}

        MansionStart(World world, ChunkGenerator118 generator, Random random, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            Rotation rotation = Rotation.values()[random.nextInt(Rotation.values().length)];
            int i = 5;
            int j = 5;
            if (rotation == Rotation.CLOCKWISE_90) {
                i = -5;
            } else if (rotation == Rotation.CLOCKWISE_180) {
                i = -5;
                j = -5;
            } else if (rotation == Rotation.COUNTERCLOCKWISE_90) {
                j = -5;
            }
            int[] heights = generator.surfaceHeights(chunkX, chunkZ);
            int lowest = Math.min(Math.min(ground(heights, 7, 7), ground(heights, 7, 7 + j)), Math.min(ground(heights, 7 + i, 7), ground(heights, 7 + i, 7 + j)));
            if (lowest < 60 + ChunkGenerator118.OFFSET) {
                this.valid = false;
                return;
            }
            BlockPos origin = new BlockPos(chunkX * 16 + 8, lowest + 1, chunkZ * 16 + 8);
            List<WoodlandMansionPieces.MansionTemplate> list = Lists.newLinkedList();
            WoodlandMansionPieces.generateMansion(world.getSaveHandler().getStructureTemplateManager(), origin, rotation, list, random);
            this.components.addAll(list);
            this.updateBoundingBox();
            this.valid = true;
        }

        private static int ground(int[] heights, int x, int z) {
            return (heights[z << 4 | x] & (ChunkGenerator118.WATER - 1)) - 1;
        }

        @Override
        public void generateStructure(World world, Random random, StructureBoundingBox area) {
            super.generateStructure(world, random, area);
            // WoodlandMansion.Start: cobblestone under the floor down to the ground.
            int floor = this.boundingBox.minY;
            for (int x = area.minX; x <= area.maxX; ++x) {
                for (int z = area.minZ; z <= area.maxZ; ++z) {
                    BlockPos pos = new BlockPos(x, floor, z);
                    if (world.isAirBlock(pos) || !this.boundingBox.isVecInside(pos)) continue;
                    boolean inside = false;
                    for (StructureComponent component : this.components) {
                        if (component.getBoundingBox().isVecInside(pos)) {
                            inside = true;
                            break;
                        }
                    }
                    if (!inside) continue;
                    for (int y = floor - 1; y > 1; --y) {
                        BlockPos below = new BlockPos(x, y, z);
                        if (!world.isAirBlock(below) && !world.getBlockState(below).getMaterial().isLiquid()) break;
                        world.setBlockState(below, Blocks.COBBLESTONE.getDefaultState(), 2);
                    }
                }
            }
        }

        @Override
        public boolean isSizeableStructure() {
            return this.valid;
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setBoolean("Valid", this.valid);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            this.valid = tag.getBoolean("Valid");
        }
    }

    private Structures118() {}
}

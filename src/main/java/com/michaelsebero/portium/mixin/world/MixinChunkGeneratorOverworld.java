package com.michaelsebero.portium.mixin.world;

import com.llamalad7.mixinextras.sugar.Local;
import com.michaelsebero.portium.mixin.accessor.MapGenScatteredFeatureAccessor;
import com.michaelsebero.portium.world.buffet.BuffetSettings;
import com.michaelsebero.portium.world.buffet.IBuffetSurface;
import com.michaelsebero.portium.world.gen.structure.OceanStructures;
import com.michaelsebero.portium.world.gen.structure.TempleLocator;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;

/**
 * Lets {@code /locate} and explorer maps find shipwrecks, ocean ruins and buried treasure, and each kind of temple by
 * its 1.13 name; and serves as a Buffet world's surface generator, built from the world's default block and fluid.
 */
@Mixin(ChunkGeneratorOverworld.class)
public abstract class MixinChunkGeneratorOverworld implements IBuffetSurface {

    @Shadow @Final private boolean mapFeaturesEnabled;
    @Shadow private MapGenScatteredFeature scatteredFeatureGenerator;
    @Shadow @Final private net.minecraft.world.World world;

    /** The rigid structure pieces near the chunk being made, worked out before its terrain (their layouts sample terrain). */
    @Unique private static final ThreadLocal<java.util.List<net.minecraft.world.gen.structure.StructureBoundingBox>> PORTIUM$PIECES = new ThreadLocal<>();

    @Inject(method = "generateChunk", at = @At("HEAD"))
    private void portium$piecesNear(int x, int z, CallbackInfoReturnable<Chunk> cir) {
        PORTIUM$PIECES.set(this.mapFeaturesEnabled ? com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.terrainFitNear(this.world, x, z)
                : java.util.Collections.emptyList());
    }

    /** 1.16's terrain makes room for villages and outposts (see JigsawStructures.fitTerrain), before the surface is laid. */
    @Inject(method = "generateChunk", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/gen/ChunkGeneratorOverworld;replaceBiomeBlocks(IILnet/minecraft/world/chunk/ChunkPrimer;[Lnet/minecraft/world/biome/Biome;)V"))
    private void portium$fitTerrain(int x, int z, CallbackInfoReturnable<Chunk> cir, @Local ChunkPrimer primer) {
        java.util.List<net.minecraft.world.gen.structure.StructureBoundingBox> pieces = PORTIUM$PIECES.get();
        PORTIUM$PIECES.remove();
        // The caves' guard keeps the ground about the pieces (not the junctions, which are points by them).
        PORTIUM$KEEP.set(pieces == null ? null : pieces.stream().filter(box -> !(box instanceof com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.Junction))
                .collect(java.util.stream.Collectors.toList()));
        if (pieces == null || pieces.isEmpty()) return;
        com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.fitTerrain(primer, x, z, pieces, net.minecraft.init.Blocks.STONE.getDefaultState(),
                net.minecraft.init.Blocks.WATER.getDefaultState(), this.world.getSeaLevel());
    }

    @Unique @Nullable private IBlockState portium$defaultBlock;
    @Unique @Nullable private IBlockState portium$defaultFluid;

    @Override
    public void portium$setDefaults(IBlockState block, IBlockState fluid) {
        this.portium$defaultBlock = block;
        this.portium$defaultFluid = fluid;
    }

    /** After the biome surfaces and before the caves, as 1.13's surfaces and carvers treat the default block. */
    @Inject(method = "generateChunk", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/gen/ChunkGeneratorOverworld;replaceBiomeBlocks(IILnet/minecraft/world/chunk/ChunkPrimer;[Lnet/minecraft/world/biome/Biome;)V"))
    private void portium$buffetDefaults(int x, int z, CallbackInfoReturnable<Chunk> cir, @Local ChunkPrimer primer) {
        if (this.portium$defaultBlock != null) BuffetSettings.replaceDefaults(primer, this.portium$defaultBlock, this.portium$defaultFluid);
        portium$snapshotStructureGround(x, z, primer);
    }

    /** The structure pieces near the chunk being made, kept from the terrain's fitting for the caves. */
    @Unique private static final ThreadLocal<java.util.List<net.minecraft.world.gen.structure.StructureBoundingBox>> PORTIUM$KEEP = new ThreadLocal<>();
    /** The chunk's blocks about those pieces before the carvers: per column (x * 16 + z), from a floor up, or null. */
    @Unique private static final ThreadLocal<IBlockState[][]> PORTIUM$GROUND = new ThreadLocal<>();
    @Unique private static final ThreadLocal<int[]> PORTIUM$FLOOR = new ThreadLocal<>();

    /**
     * Caves don't run through villages and outposts: what's about their pieces (8 blocks around, from 10 below them
     * up) is noted before the carvers and put back after, so no cave opens under or through a building. Deeper caves
     * stay.
     */
    @Unique
    private static void portium$snapshotStructureGround(int chunkX, int chunkZ, ChunkPrimer primer) {
        java.util.List<net.minecraft.world.gen.structure.StructureBoundingBox> pieces = PORTIUM$KEEP.get();
        PORTIUM$KEEP.remove();
        PORTIUM$GROUND.remove();
        if (pieces == null || pieces.isEmpty() || Boolean.getBoolean("portium.dev.noVillageCaveGuard")) return;
        IBlockState[][] columns = new IBlockState[256][];
        int[] floors = new int[256];
        boolean any = false;
        for (net.minecraft.world.gen.structure.StructureBoundingBox piece : pieces) {
            int minX = Math.max(piece.minX - 8, chunkX << 4), maxX = Math.min(piece.maxX + 8, (chunkX << 4) + 15);
            int minZ = Math.max(piece.minZ - 8, chunkZ << 4), maxZ = Math.min(piece.maxZ + 8, (chunkZ << 4) + 15);
            if (minX > maxX || minZ > maxZ) continue;
            int floor = Math.max(1, piece.minY - 10);
            for (int bx = minX; bx <= maxX; bx++) for (int bz = minZ; bz <= maxZ; bz++) {
                int column = (bx & 15) * 16 + (bz & 15);
                if (columns[column] != null && floors[column] <= floor) continue;
                IBlockState[] states = new IBlockState[256 - floor];
                for (int y = floor; y < 256; y++) states[y - floor] = primer.getBlockState(bx & 15, y, bz & 15);
                columns[column] = states;
                floors[column] = floor;
                any = true;
            }
        }
        if (!any) return;
        PORTIUM$GROUND.set(columns);
        PORTIUM$FLOOR.set(floors);
    }

    @Inject(method = "generateChunk", at = @At(value = "NEW", target = "net/minecraft/world/chunk/Chunk"))
    private void portium$restoreStructureGround(int x, int z, CallbackInfoReturnable<Chunk> cir, @Local ChunkPrimer primer) {
        IBlockState[][] columns = PORTIUM$GROUND.get();
        int[] floors = PORTIUM$FLOOR.get();
        PORTIUM$GROUND.remove();
        PORTIUM$FLOOR.remove();
        if (columns == null || floors == null) return;
        for (int column = 0; column < 256; column++) {
            IBlockState[] states = columns[column];
            if (states == null) continue;
            int bx = column >> 4, bz = column & 15, floor = floors[column];
            for (int y = floor; y < 256; y++) {
                IBlockState before = states[y - floor];
                if (primer.getBlockState(bx, y, bz) != before) primer.setBlockState(bx, y, bz, before);
            }
        }
    }

    @Inject(method = "isInsideStructure", at = @At("HEAD"), cancellable = true)
    private void portium$insideNewStructures(World world, String name, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.isOurs(name)
                && com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.generatesIn(world)) {
            cir.setReturnValue(com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.isInside(world, name, pos));
        }
    }

    @Inject(method = "getNearestStructurePos", at = @At("HEAD"), cancellable = true)
    private void portium$locateNewStructures(World world, String name, BlockPos pos, boolean findUnexplored, CallbackInfoReturnable<BlockPos> cir) {
        if (com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.isOurs(name)
                && com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.generatesIn(world)) {
            cir.setReturnValue(com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures.findNearest(world, name, pos));
        } else if (OceanStructures.isOurs(name)) {
            cir.setReturnValue(OceanStructures.findNearest(world, name, pos));
        } else if (TempleLocator.isTempleName(name)) {
            cir.setReturnValue(this.mapFeaturesEnabled && this.scatteredFeatureGenerator != null
                    ? TempleLocator.findNearest(world, name, pos, ((MapGenScatteredFeatureAccessor) this.scatteredFeatureGenerator).portium$getSpacing()) : null);
        }
    }
}

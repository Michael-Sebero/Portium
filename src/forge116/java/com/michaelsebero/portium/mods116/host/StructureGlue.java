package com.michaelsebero.portium.mods116.host;

import com.michaelsebero.portium.mods116.shim.WorldShims116;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.world.IStructureReader;
import net.minecraft.world.gen.feature.structure.Structure;
import net.minecraft.world.gen.feature.structure.StructureManager;
import net.minecraft.world.gen.feature.structure.StructureStart;
import net.minecraft.world.server.ServerWorld;

import java.util.stream.Stream;

/**
 * 1.16's per-world structure manager, where a world's structure starts are kept: 1.12's worlds keep no 1.16 structure
 * starts, so a world has none ({@code getStructureManager()} is null) and the manager's queries, redirected here with
 * it as their first argument, find no structures (Wither Storm's bowels search copes with that).
 */
public final class StructureGlue {

    public static StructureManager structureManager(ServerWorld world) {
        return null;
    }

    /** {@code getStructureStart(section, structure, chunk)}: none (1.16 gives null when a chunk has none). */
    public static StructureStart<?> start(StructureManager manager, SectionPos section, Structure<?> structure, IStructureReader chunk) {
        return null;
    }

    /** {@code getStructureAt(pos, strict, structure)}: the empty start, as 1.16 gives when there is none. */
    public static StructureStart<?> startAt(StructureManager manager, BlockPos pos, boolean strict, Structure<?> structure) {
        return (StructureStart<?>) WorldShims116.emptyStructureStart();
    }

    public static Stream<? extends StructureStart<?>> starts(StructureManager manager, SectionPos section, Structure<?> structure) {
        return Stream.empty();
    }

    public static boolean generatesFeatures(StructureManager manager) {
        return false;
    }

    public static void setStart(StructureManager manager, SectionPos section, Structure<?> structure, StructureStart<?> start, IStructureReader chunk) {}

    public static void addReference(StructureManager manager, SectionPos section, Structure<?> structure, long reference, IStructureReader chunk) {}

    private StructureGlue() {}
}

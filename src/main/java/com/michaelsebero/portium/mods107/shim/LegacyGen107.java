package com.michaelsebero.portium.mods107.shim;

import com.michaelsebero.portium.mods107.api.LegacyWorldGen107;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 1.7.10 world generators, run by Portium. A generator that builds block by block (Thaumcraft's Outer Lands maze: thousands
 * of blocks a cell) pays 1.12's relighting for every block, and a player entering waits in the dark while it runs. In a
 * world without sky light, while a generator runs, blocks go straight into chunks no player is watching, and only the
 * ones that give light (or gave it) are relit afterwards: block light is all such a world has. Watched chunks, and
 * worlds with sky light, keep 1.12's full path.
 */
public final class LegacyGen107 {

    private static final ThreadLocal<Run> ACTIVE = new ThreadLocal<>();

    private static final class Run {
        final World world;
        final List<BlockPos> lights = new ArrayList<>();

        Run(World world) {
            this.world = world;
        }
    }

    private LegacyGen107() {}

    /** The generator's 1.7.10 {@code generate}, with the fast path on for its world while it runs. */
    public static void run(LegacyWorldGen107 generator, Random random, int chunkX, int chunkZ, World world, IChunkProvider provider) {
        if (OFF.contains(generator.getClass())) return;
        try {
            runGuarded(generator, random, chunkX, chunkZ, world, provider);
        } catch (RuntimeException | LinkageError e) {
            // A 1.7.10 generator failing on something Portium doesn't provide yet (or a bug of its own): switched off,
            // as a failing event handler is, instead of ending the world's tick (a crash for 1.12).
            if (OFF.add(generator.getClass())) {
                org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").error("1.7.10 mod problem: world generator {} failed and was switched off",
                        generator.getClass().getName(), e);
                com.michaelsebero.portium.diagnostics.ProblemReport.record("1.7.10 world generator " + generator.getClass().getName() + " was switched off", e);
            }
        }
    }

    private static final java.util.Set<Class<?>> OFF = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void runGuarded(LegacyWorldGen107 generator, Random random, int chunkX, int chunkZ, World world, IChunkProvider provider) {
        Run outer = ACTIVE.get();
        boolean fast = world instanceof WorldServer && !world.provider.hasSkyLight() && (outer == null || outer.world != world);
        if (!fast) {
            generator.portium$generate(random, chunkX, chunkZ, world, provider, provider);
            return;
        }
        Run run = new Run(world);
        ACTIVE.set(run);
        try {
            generator.portium$generate(random, chunkX, chunkZ, world, provider, provider);
        } finally {
            ACTIVE.set(outer);
            for (BlockPos pos : run.lights) {
                if (world.isBlockLoaded(pos)) world.checkLightFor(EnumSkyBlock.BLOCK, pos);
            }
        }
    }

    /** 1.7.10's {@code world.setBlock(x, y, z, block, meta, flags)}. */
    public static boolean set(World world, BlockPos pos, IBlockState state, int flags) {
        Run run = ACTIVE.get();
        if (run == null || run.world != world || pos.getY() < 0 || pos.getY() >= 256
                || ((WorldServer) world).getPlayerChunkMap().contains(pos.getX() >> 4, pos.getZ() >> 4)) {
            return world.setBlockState(pos, state, flags);
        }
        Chunk chunk = world.getChunk(pos);
        IBlockState old = chunk.setBlockState(pos, state);
        if (old == null) return false;
        if (state.getLightValue(world, pos) > 0 || old.getLightValue(world, pos) > 0) run.lights.add(pos.toImmutable());
        if ((flags & 1) != 0) world.notifyNeighborsRespectDebug(pos, old.getBlock(), true);
        return true;
    }
}

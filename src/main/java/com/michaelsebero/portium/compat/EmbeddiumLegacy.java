package com.michaelsebero.portium.compat;

import com.michaelsebero.portium.Portium;
import com.michaelsebero.portium.world.waterlog.Waterlogging;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.chunk.Chunk;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.BiPredicate;

/**
 * Embeddium Legacy meshes sections from its own copy of the world, not vanilla's {@code ChunkCache}, and replaces
 * {@code RenderChunk#rebuildChunk}. Its public API (optional, reached by reflection) gives waterlogging what it needs:
 * the chunk behind the copy, for the waterlog bits, and a way to put waterlogged blocks into the translucent layer,
 * where their water is drawn (what {@code MixinRenderChunk} does for vanilla).
 */
public final class EmbeddiumLegacy {

    private static final Class<?> SOURCE_CHUNK_ACCESS = findClass("com.michaelsebero.embeddiumlegacy.api.world.SourceChunkAccess");
    private static final MethodHandle GET_SOURCE_CHUNK = findSourceChunk();

    /** The chunk behind Embeddium Legacy's meshing view of the world, or null if {@code access} is something else. */
    @Nullable
    public static Chunk sourceChunk(IBlockAccess access, int chunkX, int chunkZ) {
        if (GET_SOURCE_CHUNK == null || !SOURCE_CHUNK_ACCESS.isInstance(access)) return null;
        try {
            // Exact-typed (adapted once, below), so the JIT links it like a direct interface call: chunk builder threads
            // ask for every block they mesh.
            return (Chunk) GET_SOURCE_CHUNK.invokeExact(access, chunkX, chunkZ);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Per chunk builder thread: the waterlog data of the chunk last asked about, in the meshing view last asked about. */
    private static final ThreadLocal<Object[]> LAST = ThreadLocal.withInitial(() -> new Object[3]);

    /**
     * The translucent-layer predicate, run by Embeddium Legacy for every block that isn't translucent in every section it
     * meshes: a section lies in one chunk, so the chunk (and its waterlog data) is looked up once per run of blocks
     * instead of through the meshing view for each.
     */
    static boolean waterloggedForMeshing(IBlockAccess access, BlockPos pos) {
        if (!Waterlogging.isEnabled()) return false;
        int chunkX = pos.getX() >> 4;
        int chunkZ = pos.getZ() >> 4;
        Object[] last = LAST.get();
        com.michaelsebero.portium.world.waterlog.WaterlogData data;
        long key = ChunkKey.of(chunkX, chunkZ);
        if (last[0] == access && last[1] instanceof Long && (Long) last[1] == key) {
            data = (com.michaelsebero.portium.world.waterlog.WaterlogData) last[2];
        } else {
            Chunk chunk = sourceChunk(access, chunkX, chunkZ);
            if (chunk == null) return Waterlogging.isWaterlogged(access, pos);
            data = ((com.michaelsebero.portium.world.waterlog.IWaterlogChunk) chunk).portium$getWaterlog();
            last[0] = access;
            last[1] = key;
            last[2] = data;
        }
        return data.get(pos.getX(), pos.getY(), pos.getZ());
    }

    private static final class ChunkKey {
        static long of(int x, int z) {
            return ((long) x << 32) | (z & 0xFFFFFFFFL);
        }
    }

    /** Client init: waterlogged blocks also render in the translucent layer, where Portium draws their water. */
    public static void registerClient() {
        if (findClass("org.taumc.celeritas.api.OptionGroupConstructionEvent") != null) {
            try {
                EmbeddiumOptions.register();
            } catch (Throwable t) {
                Portium.LOGGER.warn("Couldn't put Portium's Biome Blend option on Embeddium Legacy's video settings", t);
            }
        }
        Class<?> hooks = findClass("com.michaelsebero.embeddiumlegacy.api.render.ChunkMeshingHooks");
        if (hooks == null) {
            Portium.LOGGER.warn("This Embeddium Legacy build has no meshing hooks (ChunkMeshingHooks): waterlogged blocks show no water with it. "
                    + "Update Embeddium Legacy.");
            return;
        }
        try {
            BiPredicate<IBlockAccess, BlockPos> waterlogged = EmbeddiumLegacy::waterloggedForMeshing;
            hooks.getMethod("addLayerPredicate", BlockRenderLayer.class, BiPredicate.class).invoke(null, BlockRenderLayer.TRANSLUCENT, waterlogged);
        } catch (Throwable t) {
            Portium.LOGGER.warn("Embeddium Legacy's meshing hooks aren't usable; waterlogged blocks may show no water with it", t);
        }
    }

    @Nullable
    private static MethodHandle findSourceChunk() {
        if (SOURCE_CHUNK_ACCESS == null) return null;
        try {
            return MethodHandles.publicLookup().findVirtual(SOURCE_CHUNK_ACCESS, "getSourceChunk", MethodType.methodType(Chunk.class, int.class, int.class))
                    .asType(MethodType.methodType(Chunk.class, IBlockAccess.class, int.class, int.class));
        } catch (Throwable t) {
            return null;
        }
    }

    @Nullable
    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name, false, EmbeddiumLegacy.class.getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    private EmbeddiumLegacy() {}
}

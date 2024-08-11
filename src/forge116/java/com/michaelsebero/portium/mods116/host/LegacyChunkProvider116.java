package com.michaelsebero.portium.mods116.host;

import com.michaelsebero.portium.mods116.shim.ChunkProviderShims116;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.chunk.AbstractChunkProvider;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.IChunk;
import net.minecraft.world.lighting.WorldLightManager;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A 1.16 chunk provider standing for a 1.12 world's, for 1.16 code that asks a world for its provider and uses it
 * (Create's fluid tanks relight through its light manager; its deployers wrap the world with it). Chunks are the
 * world's; the light manager's checks are 1.12's relighting.
 */
public final class LegacyChunkProvider116 extends AbstractChunkProvider {

    private static final Map<Object, LegacyChunkProvider116> BY_WORLD = Collections.synchronizedMap(new WeakHashMap<>());
    /** Per class of a mod's own world: its method giving its own 1.16 provider, or none. */
    private static final Map<Class<?>, java.util.Optional<java.lang.reflect.Method>> OWN = Collections.synchronizedMap(new WeakHashMap<>());

    private final Object world;
    private final WorldLightManager light;

    private LegacyChunkProvider116(Object world) {
        this.world = world;
        this.light = new Light(this, world);
    }

    /**
     * 1.16's {@code world.getChunkProvider()}: a mod's own world's own provider (Create's wrapped worlds keep the one
     * they were given), else the stand-in for the 1.12 world's, made once per world.
     */
    public static AbstractChunkProvider provider(Object world) {
        java.lang.reflect.Method own = OWN.computeIfAbsent(world.getClass(), LegacyChunkProvider116::ownProvider).orElse(null);
        if (own != null) {
            try {
                return (AbstractChunkProvider) own.invoke(world);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("A 1.16 world's chunk provider failed", e);
            }
        }
        LegacyChunkProvider116 provider = BY_WORLD.get(world);
        if (provider == null) {
            provider = new LegacyChunkProvider116(world);
            BY_WORLD.put(world, provider);
        }
        return provider;
    }

    private static java.util.Optional<java.lang.reflect.Method> ownProvider(Class<?> type) {
        for (Class<?> c = type; c != null && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
            for (java.lang.reflect.Method method : c.getDeclaredMethods()) {
                if (method.getParameterCount() == 0 && !java.lang.reflect.Modifier.isStatic(method.getModifiers())
                        && AbstractChunkProvider.class.isAssignableFrom(method.getReturnType())) {
                    method.setAccessible(true);
                    return java.util.Optional.of(method);
                }
            }
        }
        return java.util.Optional.empty();
    }

    @Nullable
    @Override
    public IChunk func_212849_a_(int x, int z, ChunkStatus status, boolean load) {
        return (IChunk) ChunkProviderShims116.chunkAt(this.world, x, z, load);
    }

    @Override
    public String func_73148_d() {
        return "Portium's 1.12 chunks";
    }

    @Override
    public WorldLightManager func_212863_j_() {
        return this.light;
    }

    @Override
    public IBlockReader func_212864_k_() {
        return (IBlockReader) this.world;
    }

    /** 1.12 lights its world itself: a check is its relight; there's never queued work. */
    private static final class Light extends WorldLightManager {

        private final Object world;

        Light(AbstractChunkProvider provider, Object world) {
            super(provider, false, false);
            this.world = world;
        }

        @Override
        public void func_215568_a(BlockPos pos) {
            ChunkProviderShims116.checkLight(this.world, pos);
        }

        @Override
        public void func_215573_a(BlockPos pos, int emission) {
            ChunkProviderShims116.checkLight(this.world, pos);
        }

        @Override
        public boolean func_215570_a() {
            return false;
        }

        @Override
        public int func_215575_a(int maxUpdates, boolean skyLight, boolean blockLight) {
            return maxUpdates;
        }
    }
}

package com.michaelsebero.portium.client;

import com.michaelsebero.portium.Portium;
import com.michaelsebero.portium.PortiumConfig;
import com.michaelsebero.portium.mixin.accessor.BiomeAccessor;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.common.Loader;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Water under shader packs (Oculus Legacy, with Embeddium Legacy). Both mods are optional and reached by reflection.
 * <ul>
 *   <li>Water drawn on behalf of another block (the water of a waterlogged cell, which Portium draws from the block's
 *   own {@code renderBlock}; a bubble column, a liquid block of its own) is attributed to {@code minecraft:water}, so the
 *   pack shades it as water instead of as kelp or an unknown block. Needs Embeddium Legacy's
 *   {@code VanillaFormatBufferBuilder#pushBlockContext}; older versions lack it and nothing changes.</li>
 *   <li>Oculus Legacy reports {@code MC_VERSION} 11202, and packs then shade water from 1.12's blue texture and ignore
 *   its tint (Complementary takes the texture's luminance). Portium's brighter grayscale 1.13 texture came out grey, so
 *   while a pack is in use water gets 1.12's texture and tint ({@code visuals.legacyWaterWithShaders}).</li>
 * </ul>
 */
public final class ShaderCompat {

    private static final MethodHandle SHADER_PACK_IN_USE = findShaderPackInUse();
    private static final Class<?> VANILLA_FORMAT_BUFFER = findClass("com.michaelsebero.embeddiumlegacy.api.shader.VanillaFormatBufferBuilder");
    private static final MethodHandle PUSH_BLOCK_CONTEXT = findVirtual(VANILLA_FORMAT_BUFFER, "pushBlockContext",
            MethodType.methodType(boolean.class, IBlockState.class, boolean.class));
    private static final MethodHandle POP_BLOCK_CONTEXT = findVirtual(VANILLA_FORMAT_BUFFER, "popBlockContext", MethodType.methodType(void.class));
    /** Per chunk builder thread: whether the fluid being drawn pushed a block context. renderFluid doesn't nest. */
    private static final ThreadLocal<boolean[]> PUSHED = ThreadLocal.withInitial(() -> new boolean[1]);

    /** Whether Oculus is rendering with a shader pack now (not its built-in fixed-function pipeline). */
    public static boolean shaderPackInUse() {
        if (SHADER_PACK_IN_USE == null) return false;
        try {
            return (boolean) SHADER_PACK_IN_USE.invoke();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Whether water should be drawn with 1.12's texture and tint now. */
    public static boolean legacyWater() {
        return PortiumConfig.visuals.legacyWaterWithShaders && shaderPackInUse();
    }

    /** 1.12's water tint: the biomes' own multipliers, 3x3 blended as 1.12 did (white for nearly all vanilla biomes). */
    public static int legacyWaterColor(IBlockAccess world, BlockPos pos) {
        if (world == null || pos == null) return 0xFFFFFF;
        int red = 0, green = 0, blue = 0;
        BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int color = ((BiomeAccessor) world.getBiome(sample.setPos(pos.getX() + dx, pos.getY(), pos.getZ() + dz))).portium$getLegacyWaterColor();
                red += color >> 16 & 255;
                green += color >> 8 & 255;
                blue += color & 255;
            }
        }
        return (red / 9 & 255) << 16 | (green / 9 & 255) << 8 | blue / 9 & 255;
    }

    /** Before water is drawn at {@code pos}: if the cell holds another block, the quads are attributed to water. */
    public static void beginWater(IBlockAccess world, BlockPos pos, BufferBuilder buffer) {
        if (PUSH_BLOCK_CONTEXT == null || !VANILLA_FORMAT_BUFFER.isInstance(buffer)) return;
        boolean pushed = false;
        Block block = world.getBlockState(pos).getBlock();
        if (block != Blocks.WATER && block != Blocks.FLOWING_WATER) {
            try {
                pushed = (boolean) PUSH_BLOCK_CONTEXT.invoke(buffer, Blocks.WATER.getDefaultState(), true);
            } catch (Throwable t) {
                Portium.LOGGER.debug("Embeddium Legacy refused a block context", t);
            }
        }
        PUSHED.get()[0] = pushed;
    }

    public static void endWater(BufferBuilder buffer) {
        if (POP_BLOCK_CONTEXT == null || !VANILLA_FORMAT_BUFFER.isInstance(buffer)) return;
        boolean[] pushed = PUSHED.get();
        if (!pushed[0]) return;
        pushed[0] = false;
        try {
            POP_BLOCK_CONTEXT.invoke(buffer);
        } catch (Throwable t) {
            Portium.LOGGER.debug("Embeddium Legacy refused to end a block context", t);
        }
    }

    private static MethodHandle findShaderPackInUse() {
        if (!Loader.isModLoaded("oculus")) return null;
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
        } catch (Throwable t) {
            Portium.LOGGER.warn("Oculus is loaded but its API isn't usable; water keeps Portium's look under shaders", t);
            return null;
        }
    }

    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name, false, ShaderCompat.class.getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    private static MethodHandle findVirtual(Class<?> owner, String name, MethodType type) {
        if (owner == null) return null;
        try {
            return MethodHandles.publicLookup().findVirtual(owner, name, type);
        } catch (Throwable t) {
            return null;
        }
    }

    private ShaderCompat() {}
}

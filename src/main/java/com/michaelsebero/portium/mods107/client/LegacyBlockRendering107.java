package com.michaelsebero.portium.mods107.client;

import com.michaelsebero.portium.mods107.Mods107;
import com.michaelsebero.portium.mods107.adapter.LegacyBlock107;
import com.michaelsebero.portium.mods107.api.RenderBlocks;
import com.michaelsebero.portium.mods107.api.Tessellator107;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 1.7.10 blocks drawn by their own code (a render type other than the plain block: a mod's rendering handler, crossed
 * squares) into the chunk 1.12 is building, as 1.7.10's chunk renderer had them draw: through RenderBlocks into the
 * tessellator, which writes into the chunk's buffer ({@link Tessellator107#portium$sink}). Called from 1.12's block
 * renderer for each block (MixinBlockRendererDispatcher), on the chunk building threads.
 */
@SideOnly(Side.CLIENT)
public final class LegacyBlockRendering107 {

    private LegacyBlockRendering107() {}

    /** Blocks whose drawing failed: drawn as their plain model from then on (logged once). */
    private static final Set<Block> FAILED = ConcurrentHashMap.newKeySet();

    /** Whether a 1.7.10 block was drawn its own way here (false: 1.12 draws its model). */
    public static boolean render(IBlockState state, BlockPos pos, IBlockAccess world, BufferBuilder buffer) {
        Block block = state.getBlock();
        if (!(block instanceof LegacyBlock107) || !Mods107.rendering() || FAILED.contains(block)) return false;
        LegacyBlock107 legacy = (LegacyBlock107) block;
        int type = legacy.func_149645_b();
        // Crossed squares (type 1, plants) are 1.12's cross model (ClientAssets107): drawn as the game's own.
        if (type == 0 || type == -1 || type == 1) return false;
        // 1.7.10's render pass: 0 the solid ones, 1 the translucent; drawn once, in that layer.
        BlockRenderLayer layer = MinecraftForgeClient.getRenderLayer();
        BlockRenderLayer wanted = legacy.func_149701_w() == 1 ? BlockRenderLayer.TRANSLUCENT : BlockRenderLayer.CUTOUT_MIPPED;
        if (layer != null && layer != wanted) return true;
        Tessellator107.portium$sink(buffer);
        try {
            // Handled even when the handler drew nothing (Thaumcraft's tables: their tile renderer draws them); 1.12's
            // generated cube isn't drawn as well.
            new RenderBlocks(world).func_147805_b(block, pos.getX(), pos.getY(), pos.getZ());
            return true;
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(block)) LogManager.getLogger("Portium/1.7.10").error("Drawing the 1.7.10 block {} failed; it's drawn as a plain block", block.getRegistryName(), e);
            return false;
        } finally {
            Tessellator107.portium$endSink();
        }
    }

    /** Whether 1.12 draws this 1.7.10 block in the layer (its own drawing goes in the one its render pass names). */
    public static boolean inLayer(LegacyBlock107 legacy, BlockRenderLayer layer) {
        int type = legacy.func_149645_b();
        if (type == 0 || type == -1 || !Mods107.rendering()) return layer == BlockRenderLayer.SOLID || layer == BlockRenderLayer.CUTOUT_MIPPED;
        return layer == (legacy.func_149701_w() == 1 ? BlockRenderLayer.TRANSLUCENT : BlockRenderLayer.CUTOUT_MIPPED);
    }
}

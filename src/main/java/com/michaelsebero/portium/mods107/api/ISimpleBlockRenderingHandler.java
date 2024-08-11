package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;

/** Forge 1.7.10's {@code ISimpleBlockRenderingHandler}: a block drawn by the mod's own code through {@code RenderBlocks}. */
public interface ISimpleBlockRenderingHandler {

    void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer);

    boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId, RenderBlocks renderer);

    boolean shouldRender3DInInventory(int modelId);

    int getRenderId();
}

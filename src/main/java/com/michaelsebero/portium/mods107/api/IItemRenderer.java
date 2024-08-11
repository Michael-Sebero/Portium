package com.michaelsebero.portium.mods107.api;

import net.minecraft.item.ItemStack;

/** Forge 1.7.10's {@code IItemRenderer}, which draws an item with OpenGL calls by render type. */
public interface IItemRenderer {

    boolean handleRenderType(ItemStack item, ItemRenderType type);

    boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper);

    void renderItem(ItemRenderType type, ItemStack item, Object... data);

    enum ItemRenderType {
        ENTITY, EQUIPPED, EQUIPPED_FIRST_PERSON, INVENTORY, FIRST_PERSON_MAP
    }

    enum ItemRendererHelper {
        ENTITY_ROTATION, ENTITY_BOBBING, EQUIPPED_BLOCK, BLOCK_3D, INVENTORY_BLOCK
    }
}

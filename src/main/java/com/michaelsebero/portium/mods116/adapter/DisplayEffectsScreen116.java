package com.michaelsebero.portium.mods116.adapter;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * What a 1.16 mod's inventory-like screens extend in place of 1.16's {@code DisplayEffectsScreen} (the player inventory's
 * base, which lists the active potion effects beside the frame): the 1.16 menu screen, so it holds widgets as 1.16's does.
 * The effect list isn't drawn on these screens.
 */
@SideOnly(Side.CLIENT)
public abstract class DisplayEffectsScreen116 extends ContainerScreen116 {

    public DisplayEffectsScreen116(Container container, InventoryPlayer playerInventory, ITextComponent title) {
        super(container, playerInventory, title);
    }
}

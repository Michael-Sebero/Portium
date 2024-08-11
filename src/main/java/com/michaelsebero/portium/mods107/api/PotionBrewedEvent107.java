package com.michaelsebero.portium.mods107.api;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.Event;

/** Forge 1.7.10's {@code PotionBrewedEvent} (1.12 has its own brewing events): kept so a mod's handler (Ars Magica 2) loads. */
public class PotionBrewedEvent107 extends Event {

    public ItemStack[] brewingStacks = new ItemStack[0];

    public PotionBrewedEvent107() {}
}

package com.michaelsebero.portium.mods116.host;

import net.minecraft.item.IItemTier;
import net.minecraft.item.ItemTier;

/** 1.16's tier of a tool, as its own {@code IItemTier}: a mod's tier as made, or vanilla's of the 1.12 material's name. */
public final class ToolGlue {

    public static IItemTier tier(Object item) {
        Object tier = com.michaelsebero.portium.mods116.shim.MiscShims116.toolTier(item);
        if (tier instanceof IItemTier) return (IItemTier) tier;
        String name = tier instanceof Enum ? ((Enum<?>) tier).name() : "WOOD";
        // 1.12 calls diamond's material EMERALD.
        if (name.equals("EMERALD")) name = "DIAMOND";
        try {
            return ItemTier.valueOf(name);
        } catch (IllegalArgumentException e) {
            return ItemTier.WOOD;
        }
    }

    private ToolGlue() {}
}

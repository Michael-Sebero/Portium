package com.michaelsebero.portium.mods107.api;

/** FML 1.7.10's {@code GameData}: the item and block registries, by 1.7.10's string names. */
public final class GameData {

    private static final FMLControlledNamespacedRegistry ITEMS = new FMLControlledNamespacedRegistry(true);
    private static final FMLControlledNamespacedRegistry BLOCKS = new FMLControlledNamespacedRegistry(false);

    public static FMLControlledNamespacedRegistry getItemRegistry() {
        return ITEMS;
    }

    public static FMLControlledNamespacedRegistry getBlockRegistry() {
        return BLOCKS;
    }

    private GameData() {}
}

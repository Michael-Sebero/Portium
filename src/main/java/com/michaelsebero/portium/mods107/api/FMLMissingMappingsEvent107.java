package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.item.Item;

import java.util.Collections;
import java.util.List;

/**
 * FML 1.7.10's {@code FMLMissingMappingsEvent}: a world names blocks or items the game no longer has. 1.12 handles
 * that through registry events, so this is never posted to 1.7.10 mods; it exists so a mod's handler for it (Witchery
 * renames old blocks) loads with the mod.
 */
public class FMLMissingMappingsEvent107 {

    public List<MissingMapping> get() {
        return Collections.emptyList();
    }

    public static class MissingMapping {
        public GameRegistryType107 type;
        public String name;
        public int id;

        public void ignore() {}

        public void warn() {}

        public void fail() {}

        public void remap(Block target) {}

        public void remap(Item target) {}
    }
}

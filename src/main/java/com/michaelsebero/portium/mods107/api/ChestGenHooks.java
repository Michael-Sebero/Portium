package com.michaelsebero.portium.mods107.api;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Forge 1.7.10's {@code ChestGenHooks}: the contents of the game's generated chests by category. 1.12's chests are filled from loot tables, which the
 * mods' entries aren't put in (they're kept here).
 */
public class ChestGenHooks {

    public static final String MINESHAFT_CORRIDOR = "mineshaftCorridor";
    public static final String PYRAMID_DESERT_CHEST = "pyramidDesertyChest";
    public static final String PYRAMID_JUNGLE_CHEST = "pyramidJungleChest";
    public static final String PYRAMID_JUNGLE_DISPENSER = "pyramidJungleDispenser";
    public static final String STRONGHOLD_CORRIDOR = "strongholdCorridor";
    public static final String STRONGHOLD_LIBRARY = "strongholdLibrary";
    public static final String STRONGHOLD_CROSSING = "strongholdCrossing";
    public static final String VILLAGE_BLACKSMITH = "villageBlacksmith";
    public static final String BONUS_CHEST = "bonusChest";
    public static final String DUNGEON_CHEST = "dungeonChest";

    private static final Map<String, ChestGenHooks> INFO = new HashMap<>();

    private final List<WeightedRandomChestContent> contents = new ArrayList<>();

    public ChestGenHooks() {}

    public ChestGenHooks(String category, WeightedRandomChestContent[] items, int min, int max) {
        java.util.Collections.addAll(this.contents, items);
        INFO.put(category, this);
    }

    public static ChestGenHooks getInfo(String category) {
        return INFO.computeIfAbsent(category, key -> new ChestGenHooks());
    }

    public static void addItem(String category, WeightedRandomChestContent item) {
        getInfo(category).addItem(item);
    }

    public static void removeItem(String category, net.minecraft.item.ItemStack stack) {
        getInfo(category).contents.removeIf(each -> each.field_76297_b.isItemEqual(stack));
    }

    public void addItem(WeightedRandomChestContent item) {
        this.contents.add(item);
    }

    public WeightedRandomChestContent[] getItems(java.util.Random random) {
        return this.contents.toArray(new WeightedRandomChestContent[0]);
    }

    public int getCount(java.util.Random random) {
        return 3 + random.nextInt(5);
    }

    public void setMin(int min) {}

    public void setMax(int max) {}
}

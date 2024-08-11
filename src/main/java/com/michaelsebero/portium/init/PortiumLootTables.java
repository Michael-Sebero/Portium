package com.michaelsebero.portium.init;

import com.michaelsebero.portium.PortiumConfig;
import com.michaelsebero.portium.Tags;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.LootFunctionManager;
import com.michaelsebero.portium.loot.ExplorationMap;
import com.michaelsebero.portium.loot.SetName;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Loot tables for Portium's mobs, and 1.13's changes to fishing. */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class PortiumLootTables {

    public static final ResourceLocation COD = register("entities/cod");
    public static final ResourceLocation SALMON = register("entities/salmon");
    public static final ResourceLocation PUFFERFISH = register("entities/pufferfish");
    public static final ResourceLocation TROPICAL_FISH = register("entities/tropical_fish");
    public static final ResourceLocation DOLPHIN = register("entities/dolphin");
    public static final ResourceLocation TURTLE = register("entities/turtle");
    public static final ResourceLocation DROWNED = register("entities/drowned");
    public static final ResourceLocation PHANTOM = register("entities/phantom");
    public static final ResourceLocation PANDA = register("entities/panda");
    public static final ResourceLocation PILLAGER = register("entities/pillager");
    public static final ResourceLocation RAVAGER = register("entities/ravager");
    public static final ResourceLocation WANDERING_TRADER = register("entities/wandering_trader");
    public static final ResourceLocation CAT = register("entities/cat");
    public static final ResourceLocation CAT_MORNING_GIFT = register("gameplay/cat_morning_gift");
    public static final ResourceLocation PIGLIN = register("entities/piglin");
    public static final ResourceLocation HOGLIN = register("entities/hoglin");
    public static final ResourceLocation ZOGLIN = register("entities/zoglin");
    public static final ResourceLocation PIGLIN_BRUTE = register("entities/piglin_brute");
    public static final ResourceLocation STRIDER = register("entities/strider");
    public static final ResourceLocation BEE = register("entities/bee");
    public static final ResourceLocation PIGLIN_BARTERING = register("gameplay/piglin_bartering");

    public static final ResourceLocation SHIPWRECK_MAP = register("chests/shipwreck_map");
    public static final ResourceLocation SHIPWRECK_SUPPLY = register("chests/shipwreck_supply");
    public static final ResourceLocation SHIPWRECK_TREASURE = register("chests/shipwreck_treasure");
    public static final ResourceLocation UNDERWATER_RUIN_SMALL = register("chests/underwater_ruin_small");
    public static final ResourceLocation UNDERWATER_RUIN_BIG = register("chests/underwater_ruin_big");
    public static final ResourceLocation BURIED_TREASURE = register("chests/buried_treasure");

    private static final ResourceLocation FISHING_TREASURE = new ResourceLocation("gameplay/fishing/treasure");
    private static final ResourceLocation FISHING_JUNK = new ResourceLocation("gameplay/fishing/junk");

    private static ResourceLocation register(String path) {
        return LootTableList.register(new ResourceLocation(Tags.MOD_ID, path));
    }

    /** Registers the tables and Portium's loot functions. */
    public static void init() {
        LootFunctionManager.registerFunction(new SetName.Serializer());
        LootFunctionManager.registerFunction(new ExplorationMap.Serializer());
        LootFunctionManager.registerFunction(new com.michaelsebero.portium.loot.SetStewEffect.Serializer());
        LootFunctionManager.registerFunction(new com.michaelsebero.portium.loot.SetInstrument.Serializer());
        com.michaelsebero.portium.loot.ModernConditions.register();
    }

    /** 1.13 fishing: nautilus shells are treasure, and lily pads become junk. */
    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (!PortiumConfig.mechanics.newFishingLoot) return;
        Item lilyPad = Item.getItemFromBlock(Blocks.WATERLILY);
        if (event.getName().equals(FISHING_TREASURE)) {
            LootPool pool = event.getTable().getPool("main");
            if (pool == null) return;
            pool.removeEntry("minecraft:waterlily");
            if (PortiumItems.NAUTILUS_SHELL == null) return;
            pool.addEntry(new LootEntryItem(PortiumItems.NAUTILUS_SHELL, 1, 0, new LootFunction[0], new LootCondition[0], Tags.MOD_ID + ":nautilus_shell"));
        } else if (event.getName().equals(FISHING_JUNK)) {
            LootPool pool = event.getTable().getPool("main");
            if (pool == null || pool.getEntry("minecraft:waterlily") != null) return;
            pool.addEntry(new LootEntryItem(lilyPad, 17, 0, new LootFunction[0], new LootCondition[0], "minecraft:waterlily"));
        }
    }

    /** 1.18: the Otherside music disc in dungeon (weight 2) and stronghold corridor (weight 1) chests. */
    @SubscribeEvent
    public static void addOtherside(LootTableLoadEvent event) {
        if (PortiumItems.MUSIC_DISC_OTHERSIDE == null) return;
        int weight = event.getName().equals(net.minecraft.world.storage.loot.LootTableList.CHESTS_SIMPLE_DUNGEON) ? 2
                : event.getName().equals(net.minecraft.world.storage.loot.LootTableList.CHESTS_STRONGHOLD_CORRIDOR) ? 1 : 0;
        if (weight == 0) return;
        LootPool pool = event.getTable().getPool("main");
        if (pool == null || pool.getEntry("minecraft:music_disc_otherside") != null) return;
        pool.addEntry(new LootEntryItem(PortiumItems.MUSIC_DISC_OTHERSIDE, weight, 0, new LootFunction[0], new LootCondition[0], "minecraft:music_disc_otherside"));
    }

    private PortiumLootTables() {}
}

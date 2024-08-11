package com.michaelsebero.portium.mods116.host;

import com.michaelsebero.portium.modern.shim.ItemShims;
import net.minecraft.block.AbstractBlock;
import net.minecraft.item.Item;
import net.minecraftforge.common.ToolType;

/** Forge 1.16's item and block property additions that take its tool types. The translator points the calls here. */
public final class ItemGlue {

    /** {@code properties.addToolType(tool, level)}: 1.12 knows tools by name. */
    public static Item.Properties addToolType(Item.Properties properties, ToolType tool, int level) {
        // A tool type not made yet (null: a mod's static order) gives the item no tool, as Forge 1.16's map would drop it.
        if (tool == null) return properties;
        return (Item.Properties) ItemShims.addToolType(properties, tool.getName(), level);
    }

    /** {@code properties.harvestTool(tool)}, by the tool's name. */
    public static AbstractBlock.Properties harvestTool(AbstractBlock.Properties properties, ToolType tool) {
        if (tool == null) return properties;
        return (AbstractBlock.Properties) (Object) ((com.michaelsebero.portium.modern.mc.block.Block$Properties) (Object) properties).portium$harvestTool(tool.getName());
    }

    /** {@code properties.food(food)}: Portium's items eat by the food's values. */
    public static Item.Properties food(Item.Properties properties, net.minecraft.item.Food food) {
        java.util.List<Object> effects = new java.util.ArrayList<>();
        java.util.List<Float> chances = new java.util.ArrayList<>();
        for (com.mojang.datafixers.util.Pair<net.minecraft.potion.EffectInstance, Float> effect : food.func_221464_f()) {
            effects.add(effect.getFirst());
            chances.add(effect.getSecond());
        }
        com.michaelsebero.portium.modern.adapter.FoodValues values = new com.michaelsebero.portium.modern.adapter.FoodValues(food.func_221466_a(),
                food.func_221469_b(), food.func_221467_c(), food.func_221468_d(), food.func_221465_e(), effects, chances);
        return (Item.Properties) (Object) ((com.michaelsebero.portium.modern.mc.item.Item$Properties) (Object) properties).portium$food(values);
    }

    private static final java.util.Map<Item, java.util.Optional<net.minecraft.item.Food>> FOODS = new java.util.concurrent.ConcurrentHashMap<>();

    /** 1.16's {@code item.getFood()}: a 1.16 mod's item's food, or 1.12's food item's values as 1.16's food; null if it isn't food. */
    @javax.annotation.Nullable
    @SuppressWarnings("unchecked")
    public static net.minecraft.item.Food foodOf(Item item) {
        return FOODS.computeIfAbsent(item, key -> {
            com.michaelsebero.portium.modern.adapter.FoodValues values = com.michaelsebero.portium.mods116.shim.ItemShims116.foodValues(key);
            if (values == null) return java.util.Optional.empty();
            net.minecraft.item.Food.Builder builder = new net.minecraft.item.Food.Builder().func_221456_a(values.hunger).func_221454_a(values.saturation);
            if (values.meat) builder.func_221451_a();
            if (values.alwaysEdible) builder.func_221455_b();
            if (values.fast) builder.func_221457_c();
            for (int i = 0; i < values.effects.size(); i++) {
                builder.func_221452_a((net.minecraft.potion.EffectInstance) values.effects.get(i), values.chances.get(i));
            }
            return java.util.Optional.of(builder.func_221453_d());
        }).orElse(null);
    }

    private ItemGlue() {}

    /** Forge 1.16's {@code item.getToolTypes(stack)}: the tools 1.12 names for it. */
    /** Forge 1.16's {@code stack.getToolTypes()}. */
    public static java.util.Set<ToolType> stackToolTypes(net.minecraft.item.ItemStack stack) {
        java.util.Set<ToolType> types = new java.util.HashSet<>();
        for (String name : com.michaelsebero.portium.mods116.shim.ItemShims116.toolClasses(stack)) types.add(ToolType.get(name));
        return types;
    }

    public static java.util.Set<ToolType> toolTypes(Item item, net.minecraft.item.ItemStack stack) {
        java.util.Set<ToolType> types = new java.util.HashSet<>();
        for (String name : com.michaelsebero.portium.mods116.shim.ItemShims116.toolClasses(item, stack)) types.add(ToolType.get(name));
        return types;
    }

    /** Forge 1.16's {@code stack.getHarvestLevel(tool, player, state)}: 1.12's, by the tool type's name. */
    public static int stackHarvestLevel(net.minecraft.item.ItemStack stack, ToolType tool, @javax.annotation.Nullable net.minecraft.entity.player.PlayerEntity player,
            @javax.annotation.Nullable net.minecraft.block.BlockState state) {
        return com.michaelsebero.portium.mods116.shim.ItemShims116.harvestLevel(stack, tool.getName(), player, state);
    }
}

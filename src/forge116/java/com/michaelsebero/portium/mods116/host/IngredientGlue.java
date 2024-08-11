package com.michaelsebero.portium.mods116.host;

import com.michaelsebero.portium.mods116.shim.IngredientShims116;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.tags.ITag;

import java.util.ArrayList;
import java.util.List;

/** {@code Ingredient.fromTag}, which takes a 1.16 tag: a named one is read by name from Portium's tags when asked. */
public final class IngredientGlue {

    @SuppressWarnings("unchecked")
    public static Ingredient fromTag(ITag<Item> tag) {
        // A tag field read before its mod set it: nothing matches.
        if (tag == null) return Ingredient.field_193370_a;
        if (tag instanceof ITag.INamedTag) return (Ingredient) IngredientShims116.fromItemTag(((ITag.INamedTag<Item>) tag).func_230234_a_());
        return (Ingredient) IngredientShims116.ofStacks(() -> {
            List<ItemStack> stacks = new ArrayList<>();
            for (Item item : tag.func_230236_b_()) stacks.add(new ItemStack(item));
            return stacks;
        });
    }

    private IngredientGlue() {}

    /**
     * Forge 1.16's ingredient types that mods register with its {@code CraftingHelper} (Immersive Engineering's fluid
     * ingredient): Portium reads ingredients itself, and asks these for the types it doesn't know.
     */
    @javax.annotation.Nullable
    private static java.lang.reflect.Field table;

    /** The ingredient a mod's serializer reads from the JSON, or null if no mod registered the type. */
    @javax.annotation.Nullable
    public static Object parse(String type, com.google.gson.JsonObject json) throws ReflectiveOperationException {
        if (table == null) {
            java.lang.reflect.Field field = net.minecraftforge.common.crafting.CraftingHelper.class.getDeclaredField("ingredients");
            field.setAccessible(true);
            table = field;
        }
        Object serializer = ((java.util.Map<?, ?>) table.get(null)).get(new net.minecraft.util.ResourceLocation(type));
        if (serializer == null) return null;
        java.lang.reflect.Method parse = serializer.getClass().getMethod("parse", com.google.gson.JsonObject.class);
        parse.setAccessible(true);
        return parse.invoke(serializer, json);
    }
}

package com.michaelsebero.portium.mods107.api;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.util.NonNullList;

import java.util.List;

/** What a 1.7.10 mod's own shapeless recipes extend (Witchery's): 1.7.10's constructor from a list of stacks. */
public class ShapelessRecipes107 extends ShapelessRecipes {

    public ShapelessRecipes107(ItemStack result, List<?> stacks) {
        super("", result == null ? ItemStack.EMPTY : result, ingredients(stacks));
    }

    private static NonNullList<Ingredient> ingredients(List<?> stacks) {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        if (stacks != null) for (Object each : stacks) if (each instanceof ItemStack) ingredients.add(Ingredient.fromStacks((ItemStack) each));
        return ingredients;
    }
}

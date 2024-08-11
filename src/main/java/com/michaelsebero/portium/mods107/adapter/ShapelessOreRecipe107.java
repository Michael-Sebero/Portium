package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapelessOreRecipe;

/** What a 1.7.10 mod's shapeless ore recipes extend: 1.7.10's constructor, without the group. */
public class ShapelessOreRecipe107 extends ShapelessOreRecipe {

    public ShapelessOreRecipe107(ItemStack result, Object... ingredients) {
        super(null, result, ingredients);
    }
}

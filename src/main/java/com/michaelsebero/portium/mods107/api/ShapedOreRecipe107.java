package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

/** What a 1.7.10 mod's own shaped ore recipes extend (Witchery's): 1.7.10's constructors, the pattern taken as 1.7.10 did. */
public class ShapedOreRecipe107 extends ShapedOreRecipe {

    public ShapedOreRecipe107(ItemStack result, Object... recipe) {
        super(null, result, com.michaelsebero.portium.mods107.shim.GameShims107.shapedPattern(recipe));
    }

    public ShapedOreRecipe107(Item result, Object... recipe) {
        this(new ItemStack(result), recipe);
    }

    public ShapedOreRecipe107(Block result, Object... recipe) {
        this(new ItemStack(result), recipe);
    }
}

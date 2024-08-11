package com.michaelsebero.portium.recipe;

import com.michaelsebero.portium.compat.LegacyItems;
import com.michaelsebero.portium.compat.LegacyItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.util.Collections;
import java.util.Map;

/** 1.17's stonecutter recipes (deepslate and copper), as 1.18.2's data has them, made here rather than fetched. */
final class Stonecutting117 {

    /** Deepslate's chain: each block cuts into the later ones and their stairs, slabs and walls. */
    private static final String[][] DEEPSLATE = {{"cobbled_deepslate", "cobbled_deepslate"}, {"polished_deepslate", "polished_deepslate"},
            {"deepslate_bricks", "deepslate_brick"}, {"deepslate_tiles", "deepslate_tile"}};

    static void addTo(Map<ResourceLocation, StonecuttingRecipes.Recipe> recipes) {
        for (int from = 0; from < DEEPSLATE.length; from++) {
            String source = DEEPSLATE[from][0];
            for (int to = from; to < DEEPSLATE.length; to++) {
                if (to > from) add(recipes, source, DEEPSLATE[to][0], 1);
                add(recipes, source, DEEPSLATE[to][1] + "_slab", 2);
                add(recipes, source, DEEPSLATE[to][1] + "_stairs", 1);
                add(recipes, source, DEEPSLATE[to][1] + "_wall", 1);
            }
        }
        add(recipes, "cobbled_deepslate", "chiseled_deepslate", 1);
        String[] stages = {"", "exposed_", "weathered_", "oxidized_"};
        for (String waxed : new String[] {"", "waxed_"}) {
            for (int i = 0; i < stages.length; i++) {
                String block = waxed + (i == 0 ? "copper_block" : stages[i] + "copper");
                String cut = waxed + stages[i] + "cut_copper";
                add(recipes, block, cut, 4);
                add(recipes, block, cut + "_stairs", 4);
                add(recipes, block, cut + "_slab", 8);
                add(recipes, cut, cut + "_stairs", 1);
                add(recipes, cut, cut + "_slab", 2);
            }
        }
    }

    private static void add(Map<ResourceLocation, StonecuttingRecipes.Recipe> recipes, String input, String result, int count) {
        LegacyItem in = LegacyItems.resolve("minecraft:" + input);
        LegacyItem out = LegacyItems.resolve("minecraft:" + result);
        if (in == null || out == null) return;
        ResourceLocation id = new ResourceLocation("minecraft", result + "_from_" + input + "_stonecutting");
        recipes.put(id, new StonecuttingRecipes.Recipe(id, Collections.singletonList(CookingRecipes.stack(in)), out.createStack(count), result));
    }

    private Stonecutting117() {}
}

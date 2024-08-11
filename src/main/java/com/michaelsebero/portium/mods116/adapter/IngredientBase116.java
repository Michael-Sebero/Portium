package com.michaelsebero.portium.mods116.adapter;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

/**
 * What a 1.16 mod's own ingredients extend (Ars Nouveau's potion ingredient): 1.12's ingredient, made from 1.16's stream
 * of item lists (a class of Minecraft 1.16.5's own, each asked for its stacks) and answering 1.16's {@code test}, which
 * 1.12 asks as {@code apply}. An ingredient that doesn't override {@code test} matches by its stacks, as 1.12's does.
 * (Ingredients made by 1.16's factories are {@link Ingredient116}.)
 */
public class IngredientBase116 extends Ingredient {

    protected IngredientBase116(Stream<?> lists) {
        super(stacksOf(lists));
    }

    private static ItemStack[] stacksOf(Stream<?> lists) {
        List<ItemStack> stacks = new ArrayList<>();
        lists.forEach(list -> {
            for (Method method : list.getClass().getMethods()) {
                if (!"func_199799_a".equals(method.getName()) || method.getParameterCount() != 0) continue;
                try {
                    method.setAccessible(true);
                    Object found = method.invoke(list);
                    if (found instanceof Collection) for (Object stack : (Collection<?>) found) stacks.add((ItemStack) stack);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("Couldn't read the stacks of an ingredient's item list " + list, e);
                }
                return;
            }
        });
        return stacks.toArray(new ItemStack[0]);
    }

    /** 1.12 asks {@code apply}; 1.16 code answers {@code test}. */
    @Override
    public boolean apply(@Nullable ItemStack stack) {
        return test(stack);
    }

    /** 1.16's: by default, as 1.12 matches. */
    public boolean test(@Nullable ItemStack stack) {
        return super.apply(stack);
    }
}

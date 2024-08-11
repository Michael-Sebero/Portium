package com.michaelsebero.portium.block.v120;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.registries.IForgeRegistryEntry;

/** DecoratedPotRecipe: brick or sherds in a diamond (top: back, left, right, bottom: front), nothing else. */
public class RecipeDecoratedPot extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {

    private final Item pot;

    public RecipeDecoratedPot(Item pot) {
        this.pot = pot;
    }

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        if (grid.getWidth() != 3 || grid.getHeight() != 3) return false;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = grid.getStackInSlot(i);
            boolean side = i == 1 || i == 3 || i == 5 || i == 7;
            if (side ? stack.isEmpty() || !DecoratedPots.isIngredient(stack) : !stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting grid) {
        Item[] faces = {grid.getStackInSlot(1).getItem(), grid.getStackInSlot(3).getItem(), grid.getStackInSlot(5).getItem(), grid.getStackInSlot(7).getItem()};
        return DecoratedPots.stack(this.pot, faces);
    }

    @Override
    public boolean canFit(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return new ItemStack(this.pot);
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}

package com.michaelsebero.portium.mods107.shim;

import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** 1.7.10's item stack, container and crafting calls, on 1.12's. */
public final class ItemShims107 {

    /** {@code ItemStack.loadItemStackFromNBT(tag)}. */
    public static ItemStack loadItemStackFromNBT(NBTTagCompound tag) {
        ItemStack stack = new ItemStack(tag);
        return stack.isEmpty() ? null : stack;
    }

    /** {@code ItemStack.areItemStacksEqual(a, b)}: null is no stack, as 1.7.10 had it. */
    public static boolean areItemStacksEqual(ItemStack a, ItemStack b) {
        return ItemStack.areItemStacksEqual(a == null ? ItemStack.EMPTY : a, b == null ? ItemStack.EMPTY : b);
    }

    /** {@code ItemStack.areItemStackTagsEqual(a, b)}: null is no stack, as 1.7.10 had it. */
    public static boolean areItemStackTagsEqual(ItemStack a, ItemStack b) {
        return ItemStack.areItemStackTagsEqual(a == null ? ItemStack.EMPTY : a, b == null ? ItemStack.EMPTY : b);
    }

    /** Forge's {@code OreDictionary.itemMatches(target, input, strict)}: null is no stack, as Forge 1.7.10 had it. */
    public static boolean itemMatches(ItemStack target, ItemStack input, boolean strict) {
        return net.minecraftforge.oredict.OreDictionary.itemMatches(target == null ? ItemStack.EMPTY : target, input == null ? ItemStack.EMPTY : input, strict);
    }

    /** {@code CraftingManager.getInstance()}: 1.12's finders are static, so there is nothing to hold. */
    public static CraftingManager craftingManager() {
        return null;
    }

    /** {@code craftingManager.findMatchingRecipe(grid, world)}: the result stack, or null. */
    public static ItemStack findMatchingRecipe(CraftingManager manager, InventoryCrafting grid, World world) {
        ItemStack result = CraftingManager.findMatchingResult(grid, world);
        return result.isEmpty() ? null : result;
    }

    /** {@code EnumHelper.addArmorMaterial(name, durability, reductions, enchantability)}. */
    public static net.minecraft.item.ItemArmor.ArmorMaterial addArmorMaterial(String name, int durability, int[] reductions, int enchantability) {
        return net.minecraftforge.common.util.EnumHelper.addArmorMaterial(name, name.toLowerCase(java.util.Locale.ROOT), durability, reductions, enchantability,
                net.minecraft.init.SoundEvents.ITEM_ARMOR_EQUIP_GENERIC, 0.0F);
    }

    private static int recipes;

    /** {@code craftingManager.addRecipe(result, pattern...)}: a shaped recipe, named by its order. */
    public static void addRecipe(CraftingManager manager, ItemStack result, Object[] pattern) {
        GameShims107.addRecipe(result, pattern);
    }

    /** {@code craftingManager.addShapelessRecipe(result, ingredients...)}. */
    public static void addShapelessRecipe(CraftingManager manager, ItemStack result, Object[] ingredients) {
        GameShims107.addShapelessRecipe(result, ingredients);
    }

    private static net.minecraft.util.ResourceLocation recipeName(ItemStack result) {
        net.minecraft.util.ResourceLocation id = result.getItem().getRegistryName();
        return new net.minecraft.util.ResourceLocation("portium107", (id == null ? "unnamed" : id.toString().replace(':', '_')) + "_" + (recipes++));
    }

    /** {@code craftingManager.getRecipeList()}. */
    public static java.util.List<net.minecraft.item.crafting.IRecipe> recipeList(CraftingManager manager) {
        java.util.List<net.minecraft.item.crafting.IRecipe> list = new java.util.ArrayList<>();
        for (net.minecraft.item.crafting.IRecipe recipe : CraftingManager.REGISTRY) list.add(recipe);
        return list;
    }

    /** {@code buffer.writeItemStackToBuffer(stack)}: null is an empty stack. */
    public static void writeStack(net.minecraft.network.PacketBuffer buffer, ItemStack stack) {
        buffer.writeItemStack(stack == null ? ItemStack.EMPTY : stack);
    }

    /** {@code buffer.readItemStackFromBuffer()}: an empty stack is null. */
    public static ItemStack readStack(net.minecraft.network.PacketBuffer buffer) {
        try {
            ItemStack stack = buffer.readItemStack();
            return stack.isEmpty() ? null : stack;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** {@code container.putStacksInSlots(stacks)}. */
    public static void putStacksInSlots(Container container, ItemStack[] stacks) {
        for (int i = 0; i < stacks.length && i < container.inventorySlots.size(); i++) container.getSlot(i).putStack(stacks[i] == null ? ItemStack.EMPTY : stacks[i]);
    }

    /** 1.7.10's armor type (0 helmet to 3 boots) as 1.12's equipment slot. */
    public static net.minecraft.inventory.EntityEquipmentSlot armorSlot(int type) {
        switch (type) {
            case 0: return net.minecraft.inventory.EntityEquipmentSlot.HEAD;
            case 1: return net.minecraft.inventory.EntityEquipmentSlot.CHEST;
            case 2: return net.minecraft.inventory.EntityEquipmentSlot.LEGS;
            default: return net.minecraft.inventory.EntityEquipmentSlot.FEET;
        }
    }

    private static ItemStack[] array(java.util.List<ItemStack> list) {
        ItemStack[] out = new ItemStack[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i).isEmpty() ? null : list.get(i);
        return out;
    }

    /** {@code inventory.mainInventory}. */
    public static ItemStack[] mainInventory(net.minecraft.entity.player.InventoryPlayer inventory) {
        return array(inventory.mainInventory);
    }

    /** {@code inventory.armorInventory}. */
    public static ItemStack[] armorInventory(net.minecraft.entity.player.InventoryPlayer inventory) {
        return array(inventory.armorInventory);
    }

    /** {@code craftingManager.addRecipe(result, pattern...)}: 1.7.10's returned the recipe. */
    public static net.minecraft.item.crafting.ShapedRecipes addShapedRecipes(CraftingManager manager, ItemStack result, Object[] pattern) {
        net.minecraftforge.common.crafting.CraftingHelper.ShapedPrimer primer = net.minecraftforge.common.crafting.CraftingHelper.parseShaped(pattern);
        net.minecraft.item.crafting.ShapedRecipes recipe = new net.minecraft.item.crafting.ShapedRecipes("", primer.width, primer.height, primer.input, result);
        GameShims107.addRecipe(recipe);
        return recipe;
    }

    /** {@code new ShapedRecipes(width, height, stacks, result)}. */
    public static net.minecraft.item.crafting.ShapedRecipes shapedRecipes(int width, int height, ItemStack[] stacks, ItemStack result) {
        net.minecraft.util.NonNullList<net.minecraft.item.crafting.Ingredient> list = net.minecraft.util.NonNullList.withSize(width * height, net.minecraft.item.crafting.Ingredient.EMPTY);
        for (int i = 0; i < stacks.length && i < list.size(); i++) if (stacks[i] != null) list.set(i, net.minecraft.item.crafting.Ingredient.fromStacks(stacks[i]));
        return new net.minecraft.item.crafting.ShapedRecipes("", width, height, list, result);
    }

    /** {@code new PotionEffect(id, duration)} and {@code (id, duration, amplifier)}. */
    public static net.minecraft.potion.PotionEffect effect(int id, int duration) {
        return PotionShims107.effect(id, duration, 0, false);
    }

    public static net.minecraft.potion.PotionEffect effect(int id, int duration, int amplifier) {
        return PotionShims107.effect(id, duration, amplifier, false);
    }

    /** {@code enchantment.effectId}. */
    public static int enchantmentId(net.minecraft.enchantment.Enchantment enchantment) {
        if (enchantment instanceof com.michaelsebero.portium.mods107.adapter.Enchantment107) return ((com.michaelsebero.portium.mods107.adapter.Enchantment107) enchantment).field_77352_x;
        return net.minecraft.enchantment.Enchantment.getEnchantmentID(enchantment);
    }

    /** {@code armor.armorType}: 0 helmet to 3 boots. */
    public static int armorType(net.minecraft.item.ItemArmor armor) {
        switch (armor.armorType) {
            case HEAD: return 0;
            case CHEST: return 1;
            case LEGS: return 2;
            default: return 3;
        }
    }

    /** {@code PotionHelper.getPotionEffects(damage, onlyDisplay)} and {@code potion.getEffects(damage)}: 1.12's potions are types, not damage values. */
    public static java.util.List<net.minecraft.potion.PotionEffect> noEffects(int damage, boolean display) {
        return new java.util.ArrayList<>();
    }

    public static java.util.List<net.minecraft.potion.PotionEffect> potionEffects(net.minecraft.item.ItemPotion potion, int damage) {
        return new java.util.ArrayList<>();
    }

    /** {@code new SlotCrafting(player, grid, result, index, x, y)}. */
    public static net.minecraft.inventory.SlotCrafting craftingSlot(net.minecraft.entity.player.EntityPlayer player, net.minecraft.inventory.IInventory grid,
                                                                  net.minecraft.inventory.IInventory result, int index, int x, int y) {
        return new com.michaelsebero.portium.mods107.adapter.SlotCrafting107(player, grid, result, index, x, y);
    }

    /** {@code recipe.recipeItems}: a stack of each ingredient (its first). */
    public static ItemStack[] recipeItems(net.minecraft.item.crafting.ShapedRecipes recipe) {
        java.util.List<net.minecraft.item.crafting.Ingredient> ingredients = recipe.getIngredients();
        ItemStack[] stacks = new ItemStack[ingredients.size()];
        for (int i = 0; i < stacks.length; i++) {
            ItemStack[] matching = ingredients.get(i).getMatchingStacks();
            stacks[i] = matching.length == 0 ? null : matching[0];
        }
        return stacks;
    }

    /** {@code shapelessRecipe.recipeItems}: a stack of each ingredient (its first). */
    public static java.util.List<ItemStack> shapelessItems(net.minecraft.item.crafting.ShapelessRecipes recipe) {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        for (net.minecraft.item.crafting.Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] matching = ingredient.getMatchingStacks();
            if (matching.length > 0) stacks.add(matching[0]);
        }
        return stacks;
    }

    /** An ingredient as 1.7.10's ore recipes held it: an ore's list of stacks, else one stack (null for none). */
    @javax.annotation.Nullable
    private static Object oreInputOf(net.minecraft.item.crafting.Ingredient ingredient) {
        ItemStack[] matching = ingredient.getMatchingStacks();
        if (matching.length == 0) return null;
        if (ingredient instanceof net.minecraftforge.oredict.OreIngredient || matching.length > 1) return new java.util.ArrayList<>(java.util.Arrays.asList(matching));
        return matching[0];
    }

    /** {@code shapedOreRecipe.getInput()}. */
    public static Object[] oreInput(net.minecraftforge.oredict.ShapedOreRecipe recipe) {
        java.util.List<net.minecraft.item.crafting.Ingredient> ingredients = recipe.getIngredients();
        Object[] input = new Object[ingredients.size()];
        for (int i = 0; i < input.length; i++) input[i] = oreInputOf(ingredients.get(i));
        return input;
    }

    /** {@code shapelessOreRecipe.getInput()}. */
    public static java.util.ArrayList<Object> oreInput(net.minecraftforge.oredict.ShapelessOreRecipe recipe) {
        java.util.ArrayList<Object> input = new java.util.ArrayList<>();
        for (net.minecraft.item.crafting.Ingredient ingredient : recipe.getIngredients()) {
            Object each = oreInputOf(ingredient);
            if (each != null) input.add(each);
        }
        return input;
    }

    /** {@code new ContainerChest(playerInventory, chest)}. */
    public static net.minecraft.inventory.ContainerChest chestContainer(net.minecraft.inventory.IInventory playerInventory, net.minecraft.inventory.IInventory chest) {
        net.minecraft.entity.player.EntityPlayer player = playerInventory instanceof net.minecraft.entity.player.InventoryPlayer ? ((net.minecraft.entity.player.InventoryPlayer) playerInventory).player : null;
        return new net.minecraft.inventory.ContainerChest(playerInventory, chest, player);
    }

    /** {@code recipe.getInput()} of a shaped ore recipe: each ingredient's stacks (a list where there are several, as 1.7.10's ore entries were). */
    public static Object[] shapedInput(net.minecraftforge.oredict.ShapedOreRecipe recipe) {
        java.util.List<Object> out = inputs(recipe.getIngredients());
        return out.toArray();
    }

    /** {@code recipe.getInput()} of a shapeless ore recipe. */
    public static java.util.ArrayList<Object> shapelessInput(net.minecraftforge.oredict.ShapelessOreRecipe recipe) {
        return new java.util.ArrayList<>(inputs(recipe.getIngredients()));
    }

    private static java.util.List<Object> inputs(java.util.List<net.minecraft.item.crafting.Ingredient> ingredients) {
        java.util.List<Object> out = new java.util.ArrayList<>();
        for (net.minecraft.item.crafting.Ingredient ingredient : ingredients) {
            ItemStack[] stacks = ingredient.getMatchingStacks();
            if (stacks.length == 0) out.add(null);
            else if (stacks.length == 1) out.add(stacks[0]);
            else out.add(new java.util.ArrayList<>(java.util.Arrays.asList(stacks)));
        }
        return out;
    }

    private ItemShims107() {}
}

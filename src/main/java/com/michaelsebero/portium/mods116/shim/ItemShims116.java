package com.michaelsebero.portium.mods116.shim;

import net.minecraft.creativetab.CreativeTabs;

/** Forge 1.16's item methods that 1.12 has another way, for 1.16 code. */
public final class ItemShims116 {

    /** The index the next creative tab takes: 1.12's own count of them. */
    public static int groupCount() {
        return CreativeTabs.getNextID();
    }

    private static final java.util.Map<CreativeTabs, String> RECIPE_FOLDERS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** 1.16's {@code setRecipeFolderName}: kept for the getter (1.12's recipe book has no folders per tab). */
    public static CreativeTabs setRecipeFolderName(CreativeTabs tab, String name) {
        RECIPE_FOLDERS.put(tab, name);
        return tab;
    }

    public static String recipeFolderName(CreativeTabs tab) {
        String name = RECIPE_FOLDERS.get(tab);
        return name != null ? name : tabLabel(tab);
    }

    /** 1.16's {@code getGroupName()}: the tab's translated label as text ("itemGroup." + label, 1.12's translation key). */
    public static net.minecraft.util.text.ITextComponent groupDisplayName(CreativeTabs tab) {
        return new net.minecraft.util.text.TextComponentTranslation("itemGroup." + tabLabel(tab));
    }

    /** A tab's label: 1.12's getter is client-only, so the field is read (servers ask too). */
    private static String tabLabel(CreativeTabs tab) {
        return net.minecraftforge.fml.common.ObfuscationReflectionHelper.getPrivateValue(CreativeTabs.class, tab, "field_78034_o");
    }

    /** Forge 1.16's {@code BrewingRecipeRegistry.addRecipe(input, ingredient, output)}, by ingredients. */
    public static boolean addBrewing(net.minecraft.item.crafting.Ingredient input, net.minecraft.item.crafting.Ingredient ingredient, net.minecraft.item.ItemStack output) {
        return net.minecraftforge.common.brewing.BrewingRecipeRegistry.addRecipe(new net.minecraftforge.common.brewing.IBrewingRecipe() {
            @Override
            public boolean isInput(net.minecraft.item.ItemStack stack) {
                return input.apply(stack);
            }

            @Override
            public boolean isIngredient(net.minecraft.item.ItemStack stack) {
                return ingredient.apply(stack);
            }

            @Override
            public net.minecraft.item.ItemStack getOutput(net.minecraft.item.ItemStack in, net.minecraft.item.ItemStack with) {
                return isInput(in) && isIngredient(with) ? output.copy() : net.minecraft.item.ItemStack.EMPTY;
            }
        });
    }

    public static net.minecraftforge.common.brewing.BrewingRecipe brewingRecipe(net.minecraft.item.crafting.Ingredient input,
            net.minecraft.item.crafting.Ingredient ingredient, net.minecraft.item.ItemStack output) {
        net.minecraft.item.ItemStack[] inputs = input.getMatchingStacks();
        net.minecraft.item.ItemStack[] ingredients = ingredient.getMatchingStacks();
        return new net.minecraftforge.common.brewing.BrewingRecipe(inputs.length > 0 ? inputs[0] : net.minecraft.item.ItemStack.EMPTY,
                ingredients.length > 0 ? ingredients[0] : net.minecraft.item.ItemStack.EMPTY, output);
    }

    /** An ingredient's first stack (1.12 Forge's brewing recipes take stacks). */
    public static net.minecraft.item.ItemStack firstStack(net.minecraft.item.crafting.Ingredient ingredient) {
        net.minecraft.item.ItemStack[] stacks = ingredient.getMatchingStacks();
        return stacks.length > 0 ? stacks[0] : net.minecraft.item.ItemStack.EMPTY;
    }

    /** Forge 1.16's {@code EnchantmentType.create(name, canEnchant)}. */
    @SuppressWarnings("unchecked")
    public static net.minecraft.enchantment.EnumEnchantmentType enchantmentType(String name, java.util.function.Predicate<?> canEnchant) {
        java.util.function.Predicate<net.minecraft.item.Item> test = (java.util.function.Predicate<net.minecraft.item.Item>) canEnchant;
        return net.minecraftforge.common.util.EnumHelper.addEnchantmentType(name, item -> item != null && test.test(item));
    }

    /** What an item feeds, as 1.14 says it: a 1.16 mod's item's food, or a 1.12 food item's own numbers; null if it isn't food. */
    @javax.annotation.Nullable
    public static com.michaelsebero.portium.modern.adapter.FoodValues foodValues(net.minecraft.item.Item item) {
        if (item instanceof com.michaelsebero.portium.modern.adapter.ModernItem) {
            Object food = ((com.michaelsebero.portium.modern.adapter.ModernItem) item).portium$getFood();
            if (food instanceof com.michaelsebero.portium.modern.adapter.FoodValues) return (com.michaelsebero.portium.modern.adapter.FoodValues) food;
        }
        if (item instanceof net.minecraft.item.ItemFood) {
            net.minecraft.item.ItemFood food = (net.minecraft.item.ItemFood) item;
            net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(item);
            return new com.michaelsebero.portium.modern.adapter.FoodValues(food.getHealAmount(stack), food.getSaturationModifier(stack), food.isWolfsFavoriteMeat(),
                    false, false, java.util.Collections.emptyList(), java.util.Collections.emptyList());
        }
        return null;
    }

    /** 1.14's {@code item.isFood()}: 1.12's food items, and 1.16 mods' items made with food. */
    public static boolean isFood(net.minecraft.item.Item item) {
        return item instanceof net.minecraft.item.ItemFood
                || item instanceof com.michaelsebero.portium.modern.adapter.ModernItem && ((com.michaelsebero.portium.modern.adapter.ModernItem) item).portium$getFood() != null;
    }

    // 1.13's stacks of an item or block, for constructor references (ItemStack::new): flattened ones are 1.12 variants.

    public static net.minecraft.item.ItemStack stack(com.michaelsebero.portium.modern.mc.util.IItemProvider item) {
        return stack(item, 1);
    }

    public static net.minecraft.item.ItemStack stack(com.michaelsebero.portium.modern.mc.util.IItemProvider item, int count) {
        return new net.minecraft.item.ItemStack(com.michaelsebero.portium.modern.flat.Flattening.stackItem(item), count,
                com.michaelsebero.portium.modern.flat.Flattening.stackMeta(item));
    }

    public static net.minecraft.item.ItemStack stack(com.michaelsebero.portium.modern.mc.util.IItemProvider item, int count, net.minecraft.nbt.NBTTagCompound nbt) {
        return new net.minecraft.item.ItemStack(com.michaelsebero.portium.modern.flat.Flattening.stackItem(item), count,
                com.michaelsebero.portium.modern.flat.Flattening.stackMeta(item), nbt);
    }

    private ItemShims116() {}

    /** 1.16's {@code arrowItem.createArrow(world, stack, shooter)}: 1.12's. */
    public static net.minecraft.entity.projectile.EntityArrow createArrow(net.minecraft.item.ItemArrow item, net.minecraft.world.World world,
            net.minecraft.item.ItemStack stack, net.minecraft.entity.EntityLivingBase shooter) {
        return item.createArrow(world, stack, shooter);
    }

    /**
     * 1.16's {@code Item.rayTrace(world, player, fluidMode)}: the block the player looks at within reach, as 1.12's
     * item ray trace finds it, stopping at fluids unless the mode (1.16's own enum) is {@code NONE}; a miss, not null.
     */
    public static com.michaelsebero.portium.modern.mc.util.math.BlockRayTraceResult rayTrace(net.minecraft.world.World world,
            net.minecraft.entity.player.EntityPlayer player, Object fluidMode) {
        boolean fluids = fluidMode != null && !"NONE".equals(fluidMode.toString());
        float pitch = player.rotationPitch, yaw = player.rotationYaw;
        net.minecraft.util.math.Vec3d start = new net.minecraft.util.math.Vec3d(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        float cosYaw = net.minecraft.util.math.MathHelper.cos(-yaw * 0.017453292F - (float) Math.PI);
        float sinYaw = net.minecraft.util.math.MathHelper.sin(-yaw * 0.017453292F - (float) Math.PI);
        float cosPitch = -net.minecraft.util.math.MathHelper.cos(-pitch * 0.017453292F);
        float sinPitch = net.minecraft.util.math.MathHelper.sin(-pitch * 0.017453292F);
        double reach = player.getEntityAttribute(net.minecraft.entity.player.EntityPlayer.REACH_DISTANCE).getAttributeValue();
        net.minecraft.util.math.Vec3d end = start.add(sinYaw * cosPitch * reach, sinPitch * reach, cosYaw * cosPitch * reach);
        net.minecraft.util.math.RayTraceResult hit = world.rayTraceBlocks(start, end, fluids, !fluids, false);
        if (hit == null) {
            net.minecraft.util.math.Vec3d look = end.subtract(start);
            return com.michaelsebero.portium.modern.mc.util.math.BlockRayTraceResult.createMiss(end,
                    net.minecraft.util.EnumFacing.getFacingFromVector((float) look.x, (float) look.y, (float) look.z), new net.minecraft.util.math.BlockPos(end));
        }
        return com.michaelsebero.portium.modern.mc.util.math.BlockRayTraceResult.of(hit);
    }

    /** Forge 1.16's {@code Rarity.create(name, color)}: Forge 1.12's enum extension, named as it's named. */
    public static net.minecraft.item.EnumRarity createRarity(String name, net.minecraft.util.text.TextFormatting color) {
        for (net.minecraft.item.EnumRarity rarity : net.minecraft.item.EnumRarity.values()) {
            if (rarity.name().equals(name)) return rarity;
        }
        return net.minecraftforge.common.util.EnumHelper.addRarity(name, color, name);
    }

    /** The tool classes 1.12 gives a stack (pickaxe, axe, shovel, hoe...). */
    /** The tool classes of a stack's item, for it. */
    public static java.util.Set<String> toolClasses(net.minecraft.item.ItemStack stack) {
        return stack.getItem().getToolClasses(stack);
    }

    public static java.util.Set<String> toolClasses(Object item, net.minecraft.item.ItemStack stack) {
        return ((net.minecraft.item.Item) item).getToolClasses(stack);
    }

    /** Forge's {@code getHarvestLevel(stack, tool, player, state)} of the stack's item (player and state as 1.16 code holds them). */
    public static int harvestLevel(net.minecraft.item.ItemStack stack, String tool, @javax.annotation.Nullable Object player, @javax.annotation.Nullable Object state) {
        if (stack.isEmpty()) return -1;
        return stack.getItem().getHarvestLevel(stack, tool, player instanceof net.minecraft.entity.player.EntityPlayer ? (net.minecraft.entity.player.EntityPlayer) player : null,
                state instanceof net.minecraft.block.state.IBlockState ? (net.minecraft.block.state.IBlockState) state : null);
    }

    /** A disc's sound from Forge's supplier, or null if its mod registers it later (a RegistryObject not yet filled). */
    @javax.annotation.Nullable
    public static Object soundIfMade(java.util.function.Supplier<?> sound) {
        try {
            return sound.get();
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** A disc made before its sound: the sound, once registered, into its field (and the disc table). */
    @SuppressWarnings("unchecked")
    public static void resolveDiscSound(Object disc) {
        try {
            Class<?> type = disc.getClass();
            while (type != null && !"net.minecraft.item.MusicDiscItem".equals(type.getName())) type = type.getSuperclass();
            if (type == null) return;
            java.lang.reflect.Field sound = type.getDeclaredField("field_185076_b");
            sound.setAccessible(true);
            if (sound.get(disc) != null) return;
            Object supplier = type.getField("portium$sound").get(disc);
            if (!(supplier instanceof java.util.function.Supplier)) return;
            Object made = soundIfMade((java.util.function.Supplier<?>) supplier);
            if (made == null) return;
            sound.set(disc, made);
            java.lang.reflect.Field table = type.getDeclaredField("field_150928_b");
            table.setAccessible(true);
            java.util.Map<Object, Object> discs = (java.util.Map<Object, Object>) table.get(null);
            if (discs.get(null) == disc) discs.remove(null);
            discs.put(made, disc);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Left without a sound, as before.
        }
    }
}

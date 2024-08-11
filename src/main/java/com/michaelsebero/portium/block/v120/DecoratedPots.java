package com.michaelsebero.portium.block.v120;

import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/** DecoratedPotPatterns and DecoratedPotBlockEntity.Decorations: the 20 sherds, and the four faces a pot shows. */
public final class DecoratedPots {

    public static final List<String> SHERDS = Arrays.asList("angler", "archer", "arms_up", "blade", "brewer", "burn", "danger", "explorer", "friend",
            "heart", "heartbreak", "howl", "miner", "mourner", "plenty", "prize", "sheaf", "shelter", "skull", "snort");

    /** back, left, right, front (1.20's order in NBT and in the recipe's diamond: top, left, right, bottom). */
    public static Item[] load(@Nullable NBTTagCompound tag) {
        Item[] items = {Items.BRICK, Items.BRICK, Items.BRICK, Items.BRICK};
        if (tag != null && tag.hasKey("sherds", 9)) {
            NBTTagList list = tag.getTagList("sherds", 8);
            for (int i = 0; i < 4 && i < list.tagCount(); i++) {
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(list.getStringTagAt(i)));
                if (item != null && item != Items.AIR) items[i] = item;
            }
        }
        return items;
    }

    public static NBTTagCompound save(Item[] items, NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Item item : items) list.appendTag(new NBTTagString(item.getRegistryName().toString()));
        tag.setTag("sherds", list);
        return tag;
    }

    public static boolean isPlain(Item[] items) {
        for (Item item : items) if (item != Items.BRICK) return false;
        return true;
    }

    /** The pattern a sherd draws ("decorated_pot_side" for a brick), as in DecoratedPotPatterns.getResourceKey. */
    public static String pattern(Item item) {
        ResourceLocation id = item.getRegistryName();
        if (id != null && id.getPath().endsWith("_pottery_sherd")) {
            String name = id.getPath().substring(0, id.getPath().length() - "_pottery_sherd".length());
            if (SHERDS.contains(name)) return name + "_pottery_pattern";
        }
        return "decorated_pot_side";
    }

    /** #decorated_pot_ingredients: brick and the sherds. */
    public static boolean isIngredient(ItemStack stack) {
        return stack.getItem() == Items.BRICK || !"decorated_pot_side".equals(pattern(stack.getItem()));
    }

    /** The pot's item with its faces. */
    public static ItemStack stack(Item pot, Item[] items) {
        ItemStack stack = new ItemStack(pot);
        if (!isPlain(items)) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag("BlockEntityTag", save(items, new NBTTagCompound()));
            stack.setTagCompound(tag);
        }
        return stack;
    }

    private DecoratedPots() {}
}

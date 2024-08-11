package com.michaelsebero.portium.item.trim;

import com.michaelsebero.portium.init.PortiumItems;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * 1.20's armour trims (ArmorTrim, TrimPattern, TrimMaterial): a pattern from a smithing template and a material from
 * an ingot or crystal, kept as 1.20 keeps them, {@code Trim: {pattern: "minecraft:coast", material: "minecraft:iron"}}.
 */
public final class ArmorTrims {

    /** 1.20.1's patterns, in its order. */
    public static final List<String> PATTERNS = Arrays.asList("sentry", "dune", "coast", "wild", "ward", "eye", "vex", "tide", "snout", "rib",
            "spire", "wayfinder", "shaper", "silence", "raiser", "host");

    /** 1.20.1's materials: name, text colour, and the index its item models use. */
    public enum Material {
        QUARTZ(0xE3D4C4, 0.1F), IRON(0xECECEC, 0.2F), NETHERITE(0x625859, 0.3F), REDSTONE(0x971607, 0.4F), COPPER(0xB4684D, 0.5F),
        GOLD(0xDEB12D, 0.6F), EMERALD(0x11A036, 0.7F), DIAMOND(0x6EECD2, 0.8F), LAPIS(0x416E97, 0.9F), AMETHYST(0x9A5CC6, 1.0F);

        public final int color;
        public final float modelIndex;

        Material(int color, float modelIndex) {
            this.color = color;
            this.modelIndex = modelIndex;
        }

        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Iron, gold, diamond and netherite trims are darker on armour of their own material. */
        public boolean hasDarker() {
            return this == IRON || this == GOLD || this == DIAMOND || this == NETHERITE;
        }

        /** The material an item gives, or null. */
        @Nullable
        public static Material of(ItemStack stack) {
            Item item = stack.getItem();
            if (item == Items.QUARTZ) return QUARTZ;
            if (item == Items.IRON_INGOT) return IRON;
            if (item == Items.REDSTONE) return REDSTONE;
            if (item == Items.GOLD_INGOT) return GOLD;
            if (item == Items.EMERALD) return EMERALD;
            if (item == Items.DIAMOND) return DIAMOND;
            if (item == Items.DYE && stack.getMetadata() == 4) return LAPIS;
            if (item != null && item == PortiumItems.NETHERITE_INGOT) return NETHERITE;
            if (item != null && item == PortiumItems.COPPER_INGOT) return COPPER;
            if (item != null && item == PortiumItems.AMETHYST_SHARD) return AMETHYST;
            return null;
        }

        @Nullable
        public static Material byName(String name) {
            for (Material material : values()) {
                if (material.getName().equals(name)) return material;
            }
            return null;
        }
    }

    /** The armour's own material, as trims name it (for the darker palettes), or null. */
    @Nullable
    public static String armorMaterial(ItemArmor armor) {
        switch (armor.getArmorMaterial()) {
            case IRON: return "iron";
            case GOLD: return "gold";
            case DIAMOND: return "diamond";
            default: return armor.getArmorMaterial().name().toLowerCase(Locale.ROOT).contains("netherite") ? "netherite" : null;
        }
    }

    /** The palette a trim material uses on a piece: {@code iron_darker} on iron armour, else {@code iron}. */
    public static String palette(Material material, @Nullable String armorMaterial) {
        return material.hasDarker() && material.getName().equals(armorMaterial) ? material.getName() + "_darker" : material.getName();
    }

    @Nullable
    public static String pattern(ItemStack stack) {
        NBTTagCompound trim = trimTag(stack);
        if (trim == null) return null;
        String pattern = bare(trim.getString("pattern"));
        return PATTERNS.contains(pattern) ? pattern : null;
    }

    @Nullable
    public static Material material(ItemStack stack) {
        NBTTagCompound trim = trimTag(stack);
        return trim == null ? null : Material.byName(bare(trim.getString("material")));
    }

    public static ItemStack withTrim(ItemStack armor, String pattern, Material material) {
        ItemStack trimmed = armor.copy();
        trimmed.setCount(1);
        NBTTagCompound trim = new NBTTagCompound();
        trim.setString("pattern", "minecraft:" + pattern);
        trim.setString("material", "minecraft:" + material.getName());
        if (!trimmed.hasTagCompound()) trimmed.setTagCompound(new NBTTagCompound());
        trimmed.getTagCompound().setTag("Trim", trim);
        return trimmed;
    }

    @Nullable
    private static NBTTagCompound trimTag(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound().hasKey("Trim", 10) ? stack.getTagCompound().getCompoundTag("Trim") : null;
    }

    private static String bare(String id) {
        return id.startsWith("minecraft:") ? id.substring(10) : id;
    }

    private ArmorTrims() {}
}

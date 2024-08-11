package com.michaelsebero.portium.item;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** 1.20's smithing templates: an armour trim's pattern, or the netherite upgrade (null pattern). */
public class ItemSmithingTemplate extends Item {

    @Nullable
    private final String pattern;

    public ItemSmithingTemplate(@Nullable String pattern) {
        this.pattern = pattern;
        setCreativeTab(CreativeTabs.MISC);
    }

    /** The trim pattern, or null for the netherite upgrade. */
    @Nullable
    public String getPattern() {
        return this.pattern;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.UNCOMMON;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return I18n.translateToLocal("item.portium.smithing_template.name");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        String kind = this.pattern == null ? "upgrade.minecraft.netherite_upgrade" : "trim_pattern.minecraft." + this.pattern;
        String prefix = this.pattern == null ? "item.minecraft.smithing_template.upgrade.netherite_upgrade." : "item.minecraft.smithing_template.armor_trim.";
        tooltip.add(TextFormatting.GRAY + I18n.translateToLocal(kind));
        tooltip.add("");
        tooltip.add(TextFormatting.GRAY + I18n.translateToLocal("item.minecraft.smithing_template.applies_to"));
        tooltip.add(" " + TextFormatting.BLUE + I18n.translateToLocal(prefix + "applies_to"));
        tooltip.add(TextFormatting.GRAY + I18n.translateToLocal("item.minecraft.smithing_template.ingredients"));
        tooltip.add(" " + TextFormatting.BLUE + I18n.translateToLocal(prefix + "ingredients"));
    }
}

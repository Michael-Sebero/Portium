package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatBase;
import net.minecraft.util.text.TextComponentString;

/** 1.7.10's {@code Achievement}: a stat that 1.12 replaced with advancements, kept so mods that make and award them load (they're not shown). */
public class Achievement extends StatBase {

    public Achievement(String id, String name, int column, int row, Item icon, Achievement parent) {
        super("achievement." + id, new TextComponentString(name));
    }

    public Achievement(String id, String name, int column, int row, Block icon, Achievement parent) {
        this(id, name, column, row, Item.getItemFromBlock(icon), parent);
    }

    public Achievement(String id, String name, int column, int row, ItemStack icon, Achievement parent) {
        this(id, name, column, row, icon.getItem(), parent);
    }

    /** {@code registerStat()}. */
    public Achievement func_75971_g() {
        return this;
    }

    /** {@code initIndependentStat()}. */
    public Achievement func_75966_h() {
        return this;
    }

    /** {@code setSpecial()}. */
    public Achievement func_75987_b() {
        return this;
    }
}

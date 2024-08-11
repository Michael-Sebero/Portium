package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.PotionShims107;
import net.minecraft.potion.Potion;

/**
 * What a 1.7.10 mod's potions extend: 1.12's potion made with 1.7.10's id, which the mod picks from {@code Potion.potionTypes}. It's kept in
 * {@link PotionShims107}'s table under that id, and handed to the registry when 1.12 takes registrations.
 */
public class Potion107 extends Potion {

    /** 1.7.10's {@code id}. */
    public final int field_76415_H;

    public Potion107(int id, boolean bad, int colour) {
        super(bad, colour);
        this.field_76415_H = id;
        PotionShims107.keep(id, this);
    }

    /** {@code getId()}. */
    public int func_76396_c() {
        return this.field_76415_H;
    }
}

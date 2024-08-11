package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.PotionShims107;
import net.minecraft.potion.PotionEffect;

/**
 * What a 1.7.10 mod's own effects extend in place of {@code PotionEffect} (Ars Magica 2's buffs): 1.7.10 named the
 * potion by its id number, 1.12 by the potion itself; these are 1.7.10's constructors over 1.12's.
 */
public class PotionEffect107 extends PotionEffect {

    public PotionEffect107(int id, int duration) {
        this(id, duration, 0, false);
    }

    public PotionEffect107(int id, int duration, int amplifier) {
        this(id, duration, amplifier, false);
    }

    public PotionEffect107(int id, int duration, int amplifier, boolean ambient) {
        super(PotionShims107.byId(id), duration, amplifier, ambient, true);
    }

    public PotionEffect107(PotionEffect other) {
        super(other);
    }
}

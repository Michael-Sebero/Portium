package com.michaelsebero.portium.mods107.shim;

import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

/** 1.7.10's potions by id, on 1.12's by object. */
public final class PotionShims107 {

    private static final Potion[] TYPES = new Potion[256];
    /** Where a 1.7.10 mod's grown copy of the potion array goes (see ReflectShims107.findField): unread. */
    @SuppressWarnings("unused")
    private static Potion[] extendedArray;
    private static boolean filled;

    /** A mod's potion made with its id. */
    public static void keep(int id, Potion potion) {
        if (id >= 0 && id < TYPES.length) {
            if (TYPES[id] != null && !(TYPES[id] instanceof com.michaelsebero.portium.mods107.adapter.Potion107))
                throw new IllegalStateException("Potion id " + id + " is taken by " + TYPES[id].getName());
            TYPES[id] = potion;
        }
    }

    /** {@code Potion.potionTypes}: 1.7.10's array by id, with 1.12's potions in the ids they had there. */
    public static Potion[] potionTypes() {
        if (!filled && Potion.REGISTRY.getKeys().iterator().hasNext()) {
            filled = true;
            for (Potion potion : Potion.REGISTRY) {
                int id = Potion.getIdFromPotion(potion);
                if (id >= 0 && id < 128 && TYPES[id] == null) TYPES[id] = potion;
            }
        }
        return TYPES;
    }

    /** The mods' potions, for the registry event. */
    public static java.util.List<Potion> kept() {
        java.util.List<Potion> list = new java.util.ArrayList<>();
        for (Potion potion : TYPES) if (potion instanceof com.michaelsebero.portium.mods107.adapter.Potion107) list.add(potion);
        return list;
    }

    /** {@code new PotionEffect(id, duration, amplifier, ambient)}. */
    /** The 1.12 potion with a 1.7.10 id (a mod's Potion107 by its own id, else the game's). */
    public static Potion byId(int id) {
        return id >= 0 && id < TYPES.length && TYPES[id] != null ? TYPES[id] : Potion.getPotionById(id);
    }

    public static PotionEffect effect(int id, int duration, int amplifier, boolean ambient) {
        Potion potion = id >= 0 && id < TYPES.length && TYPES[id] != null ? TYPES[id] : Potion.getPotionById(id);
        return new PotionEffect(potion, duration, amplifier, ambient, true);
    }

    /** {@code potion.id}. */
    public static int id(Potion potion) {
        if (potion instanceof com.michaelsebero.portium.mods107.adapter.Potion107) return ((com.michaelsebero.portium.mods107.adapter.Potion107) potion).field_76415_H;
        return Potion.getIdFromPotion(potion);
    }

    private PotionShims107() {}
}

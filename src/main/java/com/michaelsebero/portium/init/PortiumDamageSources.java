package com.michaelsebero.portium.init;

import net.minecraft.util.DamageSource;

public final class PortiumDamageSources {

    /** Dolphins drying out on land (1.13). */
    public static final DamageSource DRYOUT = new DamageSource("dryout");

    /** Moving inside a grown sweet berry bush (1.14). */
    public static final DamageSource SWEET_BERRY_BUSH = new DamageSource("sweetBerryBush");

    /** Falling onto a stalagmite (1.17). */
    public static final DamageSource STALAGMITE = new DamageSource("stalagmite").setDamageBypassesArmor();

    /** A falling stalactite (1.17). */
    public static final DamageSource FALLING_STALACTITE = new DamageSource("fallingStalactite");

    /** Freezing in powder snow (1.17). */
    public static final DamageSource FREEZE = new DamageSource("freeze").setDamageBypassesArmor();

    private PortiumDamageSources() {}
}

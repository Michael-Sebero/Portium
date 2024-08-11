package com.michaelsebero.portium.block.sculk;

/**
 * The 1.17 game events that are vibrations, with the frequency a sculk sensor reports for each (its comparator
 * output), as far as 1.12 has the things that cause them. {@link #quiet} ones are left out when a sneaking entity
 * causes them.
 */
public enum Vibration {
    STEP(1, true), SWIM(3, true), HIT_GROUND(5, true), SPLASH(6, false), BLOCK_CHANGE(6, false), PROJECTILE_SHOOT(7, true), DRINKING_FINISH(7, false),
    PRIME_FUSE(7, false), PROJECTILE_LAND(8, false), EAT(8, false), MOB_INTERACT(8, false), ENTITY_DAMAGED(8, false), EQUIP(9, false), SHEAR(9, false),
    BLOCK_CLOSE(10, false), BLOCK_UNSWITCH(10, false), BLOCK_UNPRESS(10, false), BLOCK_OPEN(11, false), BLOCK_SWITCH(11, false), BLOCK_PRESS(11, false),
    ENTITY_PLACE(12, false), BLOCK_PLACE(12, false), FLUID_PLACE(12, false), ENTITY_KILLED(13, false), BLOCK_DESTROY(13, false), FLUID_PICKUP(13, false),
    FISHING_ROD_REEL_IN(14, false), CONTAINER_CLOSE(14, false), PISTON_CONTRACT(14, false), PISTON_EXTEND(15, false), CONTAINER_OPEN(15, false),
    FISHING_ROD_CAST(15, false), EXPLODE(15, false), LIGHTNING_STRIKE(15, false),
    /** 1.19: a sculk sensor activating, which only shriekers and wardens hear. */
    SCULK_SENSOR_TENDRILS_CLICKING(0, false),
    /** 1.19: a sculk shrieker shrieking, which only wardens hear. */
    SHRIEK(0, false);

    public final int frequency;
    public final boolean quiet;

    Vibration(int frequency, boolean quiet) {
        this.frequency = frequency;
        this.quiet = quiet;
    }

    /** Whether sculk sensors hear it (1.19's vibrations tag); shriekers and wardens have their own lists. */
    public boolean sensorHears() {
        return this != SCULK_SENSOR_TENDRILS_CLICKING && this != SHRIEK;
    }
}

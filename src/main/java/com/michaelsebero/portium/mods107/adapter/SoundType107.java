package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.LegacyBlocks107;
import net.minecraft.block.SoundType;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundEvent;

/**
 * What a 1.7.10 mod's block sounds extend: 1.12's {@code SoundType} whose sounds are the ones 1.7.10's methods name ("dig.stone",
 * "step.stone", or what a mod's override says), looked up when they're asked for.
 */
public class SoundType107 extends SoundType {

    /** {@code soundName}. */
    public final String field_150501_a;
    private final String name;
    private final float volume;
    private final float pitch;

    public SoundType107(String name, float volume, float pitch) {
        super(volume, pitch, SoundEvents.BLOCK_STONE_BREAK, SoundEvents.BLOCK_STONE_STEP, SoundEvents.BLOCK_STONE_PLACE, SoundEvents.BLOCK_STONE_HIT, SoundEvents.BLOCK_STONE_FALL);
        this.name = name;
        this.field_150501_a = name;
        this.volume = volume;
        this.pitch = pitch;
    }

    /** {@code getBreakSound()}: the name of the sound of breaking. */
    public String func_150495_a() {
        return "dig." + this.name;
    }

    /** {@code func_150496_b()}: the name of the sound of placing. */
    public String func_150496_b() {
        return func_150495_a();
    }

    /** {@code getStepResourcePath()}: the name of the sound of stepping. */
    public String func_150498_e() {
        return "step." + this.name;
    }

    /** {@code getVolume()}. */
    public float func_150497_c() {
        return this.volume;
    }

    /** {@code getPitch()}. */
    public float func_150494_d() {
        return this.pitch;
    }

    @Override
    public float getVolume() {
        return func_150497_c();
    }

    @Override
    public float getPitch() {
        return func_150494_d();
    }

    @Override
    public SoundEvent getBreakSound() {
        return LegacyBlocks107.sound(func_150495_a());
    }

    @Override
    public SoundEvent getPlaceSound() {
        return LegacyBlocks107.sound(func_150496_b());
    }

    @Override
    public SoundEvent getStepSound() {
        return LegacyBlocks107.sound(func_150498_e());
    }

    @Override
    public SoundEvent getHitSound() {
        return getStepSound();
    }

    @Override
    public SoundEvent getFallSound() {
        return getStepSound();
    }
}

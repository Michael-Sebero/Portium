package com.michaelsebero.portium.entity.monster.warden;

import com.michaelsebero.portium.init.PortiumSounds;

import net.minecraft.util.SoundEvent;

/** 1.19's AngerLevel: calm under 40, agitated under 80, angry from 80, each with its own sounds. */
public enum AngerLevel {
    CALM(0), AGITATED(40), ANGRY(80);

    private final int minimumAnger;

    AngerLevel(int minimumAnger) {
        this.minimumAnger = minimumAnger;
    }

    public int getMinimumAnger() {
        return this.minimumAnger;
    }

    public SoundEvent getAmbientSound() {
        return this == CALM ? PortiumSounds.ENTITY_WARDEN_AMBIENT : this == AGITATED ? PortiumSounds.ENTITY_WARDEN_AGITATED : PortiumSounds.ENTITY_WARDEN_ANGRY;
    }

    public SoundEvent getListeningSound() {
        return this == CALM ? PortiumSounds.ENTITY_WARDEN_LISTENING : PortiumSounds.ENTITY_WARDEN_LISTENING_ANGRY;
    }

    public static AngerLevel byAnger(int anger) {
        return anger >= ANGRY.minimumAnger ? ANGRY : anger >= AGITATED.minimumAnger ? AGITATED : CALM;
    }

    public boolean isAngry() {
        return this == ANGRY;
    }
}

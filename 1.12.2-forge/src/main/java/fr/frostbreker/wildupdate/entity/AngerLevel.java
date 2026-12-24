package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.util.SoundEvent;

public enum AngerLevel {
    CALM(0),
    AGITATED(40),
    ANGRY(80);

    private final int minimumAnger;

    AngerLevel(int minimumAnger) {
        this.minimumAnger = minimumAnger;
    }

    public int getMinimumAnger() {
        return minimumAnger;
    }

    public boolean isAngry() {
        return this == ANGRY;
    }

    public SoundEvent getAmbientSound() {
        switch (this) {
            case AGITATED: return ModSounds.WARDEN_AGITATED;
            case ANGRY: return ModSounds.WARDEN_ANGRY;
            default: return ModSounds.WARDEN_AMBIENT;
        }
    }

    public SoundEvent getListeningSound() {
        return this == CALM ? ModSounds.WARDEN_LISTENING : ModSounds.WARDEN_LISTENING_ANGRY;
    }

    public static AngerLevel byAnger(int anger) {
        if (anger >= ANGRY.minimumAnger) return ANGRY;
        if (anger >= AGITATED.minimumAnger) return AGITATED;
        return CALM;
    }
}

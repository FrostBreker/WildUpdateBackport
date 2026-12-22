package fr.frostbreker.wildupdate.entity.warden;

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
            case AGITATED: return ModSounds.WARDEN_AGITATED.get();
            case ANGRY: return ModSounds.WARDEN_ANGRY.get();
            default: return ModSounds.WARDEN_AMBIENT.get();
        }
    }

    public SoundEvent getListeningSound() {
        return this == CALM ? ModSounds.WARDEN_LISTENING.get() : ModSounds.WARDEN_LISTENING_ANGRY.get();
    }

    public static AngerLevel byAnger(int anger) {
        if (anger >= ANGRY.minimumAnger) return ANGRY;
        if (anger >= AGITATED.minimumAnger) return AGITATED;
        return CALM;
    }
}

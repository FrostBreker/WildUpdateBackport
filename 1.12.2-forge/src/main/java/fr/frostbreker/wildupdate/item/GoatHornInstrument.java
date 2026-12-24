package fr.frostbreker.wildupdate.item;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

public enum GoatHornInstrument {
    PONDER("ponder_goat_horn", false, () -> ModSounds.GOAT_HORN_SOUND_0),
    SING("sing_goat_horn", false, () -> ModSounds.GOAT_HORN_SOUND_1),
    SEEK("seek_goat_horn", false, () -> ModSounds.GOAT_HORN_SOUND_2),
    FEEL("feel_goat_horn", false, () -> ModSounds.GOAT_HORN_SOUND_3),
    ADMIRE("admire_goat_horn", true, () -> ModSounds.GOAT_HORN_SOUND_4),
    CALL("call_goat_horn", true, () -> ModSounds.GOAT_HORN_SOUND_5),
    YEARN("yearn_goat_horn", true, () -> ModSounds.GOAT_HORN_SOUND_6),
    DREAM("dream_goat_horn", true, () -> ModSounds.GOAT_HORN_SOUND_7);

    public static final int USE_DURATION = 140;
    public static final float RANGE = 256.0F;

    private static final List<GoatHornInstrument> REGULAR = Arrays.asList(PONDER, SING, SEEK, FEEL);
    private static final List<GoatHornInstrument> SCREAMING = Arrays.asList(ADMIRE, CALL, YEARN, DREAM);

    private final String name;
    private final ResourceLocation id;
    private final boolean screaming;
    private final Supplier<SoundEvent> sound;

    GoatHornInstrument(String name, boolean screaming, Supplier<SoundEvent> sound) {
        this.name = name;
        this.id = WildUpdateMod.id(name);
        this.screaming = screaming;
        this.sound = sound;
    }

    public String getName() {
        return name;
    }

    public ResourceLocation getId() {
        return id;
    }

    public boolean isScreaming() {
        return screaming;
    }

    public SoundEvent getSound() {
        return sound.get();
    }

    public String getTranslationKey() {
        return "instrument." + WildUpdateMod.MOD_ID + "." + name;
    }

    public static GoatHornInstrument byId(String idStr) {
        if (idStr != null && !idStr.isEmpty()) {
            String path = idStr.contains(":") ? idStr.substring(idStr.indexOf(':') + 1) : idStr;
            for (GoatHornInstrument inst : values()) {
                if (inst.name.equals(path)) {
                    return inst;
                }
            }
        }
        return PONDER;
    }

    public static GoatHornInstrument randomRegular(Random random) {
        return REGULAR.get(random.nextInt(REGULAR.size()));
    }

    public static GoatHornInstrument randomScreaming(Random random) {
        return SCREAMING.get(random.nextInt(SCREAMING.size()));
    }

    public static GoatHornInstrument randomAny(Random random) {
        GoatHornInstrument[] all = values();
        return all[random.nextInt(all.length)];
    }
}

package fr.frostbreker.wildupdate.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class WildClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue DARKNESS_EFFECT_SCALE;
    public static final ForgeConfigSpec.BooleanValue BIOME_MUSIC;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("WildUpdateBackport — Client configuration").push("client");

        DARKNESS_EFFECT_SCALE = builder
                .comment("Controls how much the Darkness effect pulses when given by a Warden or Sculk Shrieker (0.0 = no pulsing, 1.0 = full vanilla pulsing).")
                .defineInRange("darknessEffectScale", 1.0D, 0.0D, 1.0D);

        BIOME_MUSIC = builder
                .comment("Enable 1.19 biome music (requires optional WildUpdate Music resource pack if OGGs are not bundled).")
                .define("biomeMusic", true);

        builder.pop();
        SPEC = builder.build();
    }

    private WildClientConfig() {
    }
}

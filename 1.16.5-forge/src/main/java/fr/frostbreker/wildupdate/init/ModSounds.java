package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.block.SoundType;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.util.ForgeSoundType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, WildUpdateMod.MOD_ID);

    // Mud
    public static final RegistryObject<SoundEvent> MUD_BREAK = register("block.mud.break");
    public static final RegistryObject<SoundEvent> MUD_STEP = register("block.mud.step");
    public static final RegistryObject<SoundEvent> MUD_PLACE = register("block.mud.place");
    public static final RegistryObject<SoundEvent> MUD_HIT = register("block.mud.hit");
    public static final RegistryObject<SoundEvent> MUD_FALL = register("block.mud.fall");

    // Packed Mud
    public static final RegistryObject<SoundEvent> PACKED_MUD_BREAK = register("block.packed_mud.break");
    public static final RegistryObject<SoundEvent> PACKED_MUD_STEP = register("block.packed_mud.step");
    public static final RegistryObject<SoundEvent> PACKED_MUD_PLACE = register("block.packed_mud.place");
    public static final RegistryObject<SoundEvent> PACKED_MUD_HIT = register("block.packed_mud.hit");
    public static final RegistryObject<SoundEvent> PACKED_MUD_FALL = register("block.packed_mud.fall");

    // Mud Bricks
    public static final RegistryObject<SoundEvent> MUD_BRICKS_BREAK = register("block.mud_bricks.break");
    public static final RegistryObject<SoundEvent> MUD_BRICKS_STEP = register("block.mud_bricks.step");
    public static final RegistryObject<SoundEvent> MUD_BRICKS_PLACE = register("block.mud_bricks.place");
    public static final RegistryObject<SoundEvent> MUD_BRICKS_HIT = register("block.mud_bricks.hit");
    public static final RegistryObject<SoundEvent> MUD_BRICKS_FALL = register("block.mud_bricks.fall");

    // Mangrove Roots
    public static final RegistryObject<SoundEvent> MANGROVE_ROOTS_BREAK = register("block.mangrove_roots.break");
    public static final RegistryObject<SoundEvent> MANGROVE_ROOTS_STEP = register("block.mangrove_roots.step");
    public static final RegistryObject<SoundEvent> MANGROVE_ROOTS_PLACE = register("block.mangrove_roots.place");
    public static final RegistryObject<SoundEvent> MANGROVE_ROOTS_HIT = register("block.mangrove_roots.hit");
    public static final RegistryObject<SoundEvent> MANGROVE_ROOTS_FALL = register("block.mangrove_roots.fall");

    // Muddy Mangrove Roots
    public static final RegistryObject<SoundEvent> MUDDY_MANGROVE_ROOTS_BREAK = register("block.muddy_mangrove_roots.break");
    public static final RegistryObject<SoundEvent> MUDDY_MANGROVE_ROOTS_STEP = register("block.muddy_mangrove_roots.step");
    public static final RegistryObject<SoundEvent> MUDDY_MANGROVE_ROOTS_PLACE = register("block.muddy_mangrove_roots.place");
    public static final RegistryObject<SoundEvent> MUDDY_MANGROVE_ROOTS_HIT = register("block.muddy_mangrove_roots.hit");
    public static final RegistryObject<SoundEvent> MUDDY_MANGROVE_ROOTS_FALL = register("block.muddy_mangrove_roots.fall");

    // Froglight
    public static final RegistryObject<SoundEvent> FROGLIGHT_BREAK = register("block.froglight.break");
    public static final RegistryObject<SoundEvent> FROGLIGHT_STEP = register("block.froglight.step");
    public static final RegistryObject<SoundEvent> FROGLIGHT_PLACE = register("block.froglight.place");
    public static final RegistryObject<SoundEvent> FROGLIGHT_HIT = register("block.froglight.hit");
    public static final RegistryObject<SoundEvent> FROGLIGHT_FALL = register("block.froglight.fall");

    // Music Disc 5 & Goat Horns
    public static final RegistryObject<SoundEvent> MUSIC_DISC_5 = register("music_disc.5");
    public static final RegistryObject<SoundEvent> GOAT_HORN_SOUND_0 = register("item.goat_horn.sound.0");
    public static final RegistryObject<SoundEvent> GOAT_HORN_SOUND_1 = register("item.goat_horn.sound.1");
    public static final RegistryObject<SoundEvent> GOAT_HORN_SOUND_2 = register("item.goat_horn.sound.2");
    public static final RegistryObject<SoundEvent> GOAT_HORN_SOUND_3 = register("item.goat_horn.sound.3");
    public static final RegistryObject<SoundEvent> GOAT_HORN_SOUND_4 = register("item.goat_horn.sound.4");
    public static final RegistryObject<SoundEvent> GOAT_HORN_SOUND_5 = register("item.goat_horn.sound.5");
    public static final RegistryObject<SoundEvent> GOAT_HORN_SOUND_6 = register("item.goat_horn.sound.6");
    public static final RegistryObject<SoundEvent> GOAT_HORN_SOUND_7 = register("item.goat_horn.sound.7");
    public static final RegistryObject<SoundEvent> GOAT_HORN_BREAK = register("entity.goat.horn_break");
    public static final RegistryObject<SoundEvent> GOAT_SCREAMING_HORN_BREAK = GOAT_HORN_BREAK;

    // Frogspawn
    public static final RegistryObject<SoundEvent> FROGSPAWN_BREAK = register("block.frogspawn.break");
    public static final RegistryObject<SoundEvent> FROGSPAWN_STEP = register("block.frogspawn.step");
    public static final RegistryObject<SoundEvent> FROGSPAWN_PLACE = register("block.frogspawn.place");
    public static final RegistryObject<SoundEvent> FROGSPAWN_HIT = register("block.frogspawn.hit");
    public static final RegistryObject<SoundEvent> FROGSPAWN_FALL = register("block.frogspawn.fall");
    public static final RegistryObject<SoundEvent> FROGSPAWN_HATCH = register("block.frogspawn.hatch");

    // Frog
    public static final RegistryObject<SoundEvent> FROG_AMBIENT = register("entity.frog.ambient");
    public static final RegistryObject<SoundEvent> FROG_DEATH = register("entity.frog.death");
    public static final RegistryObject<SoundEvent> FROG_EAT = register("entity.frog.eat");
    public static final RegistryObject<SoundEvent> FROG_HURT = register("entity.frog.hurt");
    public static final RegistryObject<SoundEvent> FROG_LAY_SPAWN = register("entity.frog.lay_spawn");
    public static final RegistryObject<SoundEvent> FROG_LONG_JUMP = register("entity.frog.long_jump");
    public static final RegistryObject<SoundEvent> FROG_STEP = register("entity.frog.step");
    public static final RegistryObject<SoundEvent> FROG_TONGUE = register("entity.frog.tongue");

    // Tadpole
    public static final RegistryObject<SoundEvent> TADPOLE_DEATH = register("entity.tadpole.death");
    public static final RegistryObject<SoundEvent> TADPOLE_FLOP = register("entity.tadpole.flop");
    public static final RegistryObject<SoundEvent> TADPOLE_GROW_UP = register("entity.tadpole.grow_up");
    public static final RegistryObject<SoundEvent> TADPOLE_HURT = register("entity.tadpole.hurt");
    public static final RegistryObject<SoundEvent> BUCKET_EMPTY_TADPOLE = register("item.bucket.empty_tadpole");
    public static final RegistryObject<SoundEvent> BUCKET_FILL_TADPOLE = register("item.bucket.fill_tadpole");

    // Allay
    public static final RegistryObject<SoundEvent> ALLAY_AMBIENT_WITH_ITEM = register("entity.allay.ambient_with_item");
    public static final RegistryObject<SoundEvent> ALLAY_AMBIENT_WITHOUT_ITEM = register("entity.allay.ambient_without_item");
    public static final RegistryObject<SoundEvent> ALLAY_DEATH = register("entity.allay.death");
    public static final RegistryObject<SoundEvent> ALLAY_HURT = register("entity.allay.hurt");
    public static final RegistryObject<SoundEvent> ALLAY_ITEM_GIVEN = register("entity.allay.item_given");
    public static final RegistryObject<SoundEvent> ALLAY_ITEM_TAKEN = register("entity.allay.item_taken");
    public static final RegistryObject<SoundEvent> ALLAY_ITEM_THROWN = register("entity.allay.item_thrown");

    // Sculk
    public static final RegistryObject<SoundEvent> SCULK_BREAK = register("block.sculk.break");
    public static final RegistryObject<SoundEvent> SCULK_CHARGE = register("block.sculk.charge");
    public static final RegistryObject<SoundEvent> SCULK_FALL = register("block.sculk.fall");
    public static final RegistryObject<SoundEvent> SCULK_HIT = register("block.sculk.hit");
    public static final RegistryObject<SoundEvent> SCULK_PLACE = register("block.sculk.place");
    public static final RegistryObject<SoundEvent> SCULK_SPREAD = register("block.sculk.spread");
    public static final RegistryObject<SoundEvent> SCULK_STEP = register("block.sculk.step");

    public static final RegistryObject<SoundEvent> SCULK_VEIN_BREAK = register("block.sculk_vein.break");
    public static final RegistryObject<SoundEvent> SCULK_VEIN_FALL = register("block.sculk_vein.fall");
    public static final RegistryObject<SoundEvent> SCULK_VEIN_HIT = register("block.sculk_vein.hit");
    public static final RegistryObject<SoundEvent> SCULK_VEIN_PLACE = register("block.sculk_vein.place");
    public static final RegistryObject<SoundEvent> SCULK_VEIN_STEP = register("block.sculk_vein.step");

    public static final RegistryObject<SoundEvent> SCULK_CATALYST_BLOOM = register("block.sculk_catalyst.bloom");
    public static final RegistryObject<SoundEvent> SCULK_CATALYST_BREAK = register("block.sculk_catalyst.break");
    public static final RegistryObject<SoundEvent> SCULK_CATALYST_FALL = register("block.sculk_catalyst.fall");
    public static final RegistryObject<SoundEvent> SCULK_CATALYST_HIT = register("block.sculk_catalyst.hit");
    public static final RegistryObject<SoundEvent> SCULK_CATALYST_PLACE = register("block.sculk_catalyst.place");
    public static final RegistryObject<SoundEvent> SCULK_CATALYST_STEP = register("block.sculk_catalyst.step");

    public static final RegistryObject<SoundEvent> SCULK_SHRIEKER_BREAK = register("block.sculk_shrieker.break");
    public static final RegistryObject<SoundEvent> SCULK_SHRIEKER_FALL = register("block.sculk_shrieker.fall");
    public static final RegistryObject<SoundEvent> SCULK_SHRIEKER_HIT = register("block.sculk_shrieker.hit");
    public static final RegistryObject<SoundEvent> SCULK_SHRIEKER_PLACE = register("block.sculk_shrieker.place");
    public static final RegistryObject<SoundEvent> SCULK_SHRIEKER_SHRIEK = register("block.sculk_shrieker.shriek");
    public static final RegistryObject<SoundEvent> SCULK_SHRIEKER_STEP = register("block.sculk_shrieker.step");

    public static final RegistryObject<SoundEvent> SCULK_SENSOR_CLICKING = register("block.sculk_sensor.clicking");
    public static final RegistryObject<SoundEvent> SCULK_SENSOR_CLICKING_STOP = register("block.sculk_sensor.clicking_stop");
    public static final RegistryObject<SoundEvent> SCULK_SENSOR_BREAK = register("block.sculk_sensor.break");
    public static final RegistryObject<SoundEvent> SCULK_SENSOR_FALL = register("block.sculk_sensor.fall");
    public static final RegistryObject<SoundEvent> SCULK_SENSOR_HIT = register("block.sculk_sensor.hit");
    public static final RegistryObject<SoundEvent> SCULK_SENSOR_PLACE = register("block.sculk_sensor.place");
    public static final RegistryObject<SoundEvent> SCULK_SENSOR_STEP = register("block.sculk_sensor.step");

    // Warden
    public static final RegistryObject<SoundEvent> WARDEN_AGITATED = register("entity.warden.agitated");
    public static final RegistryObject<SoundEvent> WARDEN_AMBIENT = register("entity.warden.ambient");
    public static final RegistryObject<SoundEvent> WARDEN_ANGRY = register("entity.warden.angry");
    public static final RegistryObject<SoundEvent> WARDEN_ATTACK_IMPACT = register("entity.warden.attack_impact");
    public static final RegistryObject<SoundEvent> WARDEN_DEATH = register("entity.warden.death");
    public static final RegistryObject<SoundEvent> WARDEN_DIG = register("entity.warden.dig");
    public static final RegistryObject<SoundEvent> WARDEN_EMERGE = register("entity.warden.emerge");
    public static final RegistryObject<SoundEvent> WARDEN_HEARTBEAT = register("entity.warden.heartbeat");
    public static final RegistryObject<SoundEvent> WARDEN_HURT = register("entity.warden.hurt");
    public static final RegistryObject<SoundEvent> WARDEN_LISTENING = register("entity.warden.listening");
    public static final RegistryObject<SoundEvent> WARDEN_LISTENING_ANGRY = register("entity.warden.listening_angry");
    public static final RegistryObject<SoundEvent> WARDEN_NEARBY_CLOSE = register("entity.warden.nearby_close");
    public static final RegistryObject<SoundEvent> WARDEN_NEARBY_CLOSER = register("entity.warden.nearby_closer");
    public static final RegistryObject<SoundEvent> WARDEN_NEARBY_CLOSEST = register("entity.warden.nearby_closest");
    public static final RegistryObject<SoundEvent> WARDEN_ROAR = register("entity.warden.roar");
    public static final RegistryObject<SoundEvent> WARDEN_SNIFF = register("entity.warden.sniff");
    public static final RegistryObject<SoundEvent> WARDEN_SONIC_BOOM = register("entity.warden.sonic_boom");
    public static final RegistryObject<SoundEvent> WARDEN_SONIC_CHARGE = register("entity.warden.sonic_charge");
    public static final RegistryObject<SoundEvent> WARDEN_STEP = register("entity.warden.step");
    public static final RegistryObject<SoundEvent> WARDEN_TENDRIL_CLICKS = register("entity.warden.tendril_clicks");
    public static final RegistryObject<SoundEvent> PARROT_IMITATE_WARDEN = register("entity.parrot.imitate.warden");

    // SoundTypes
    public static final SoundType SOUND_TYPE_MUD = new ForgeSoundType(
            1.0F, 1.0F, MUD_BREAK, MUD_STEP, MUD_PLACE, MUD_HIT, MUD_FALL);
    public static final SoundType SOUND_TYPE_PACKED_MUD = new ForgeSoundType(
            1.0F, 1.0F, PACKED_MUD_BREAK, PACKED_MUD_STEP, PACKED_MUD_PLACE, PACKED_MUD_HIT, PACKED_MUD_FALL);
    public static final SoundType SOUND_TYPE_MUD_BRICKS = new ForgeSoundType(
            1.0F, 1.0F, MUD_BRICKS_BREAK, MUD_BRICKS_STEP, MUD_BRICKS_PLACE, MUD_BRICKS_HIT, MUD_BRICKS_FALL);
    public static final SoundType SOUND_TYPE_MANGROVE_ROOTS = new ForgeSoundType(
            1.0F, 1.0F, MANGROVE_ROOTS_BREAK, MANGROVE_ROOTS_STEP, MANGROVE_ROOTS_PLACE, MANGROVE_ROOTS_HIT, MANGROVE_ROOTS_FALL);
    public static final SoundType SOUND_TYPE_MUDDY_MANGROVE_ROOTS = new ForgeSoundType(
            1.0F, 1.0F, MUDDY_MANGROVE_ROOTS_BREAK, MUDDY_MANGROVE_ROOTS_STEP, MUDDY_MANGROVE_ROOTS_PLACE, MUDDY_MANGROVE_ROOTS_HIT, MUDDY_MANGROVE_ROOTS_FALL);
    public static final SoundType SOUND_TYPE_FROGLIGHT = new ForgeSoundType(
            1.0F, 1.0F, FROGLIGHT_BREAK, FROGLIGHT_STEP, FROGLIGHT_PLACE, FROGLIGHT_HIT, FROGLIGHT_FALL);
    public static final SoundType SOUND_TYPE_FROGSPAWN = new ForgeSoundType(
            1.0F, 1.0F, FROGSPAWN_BREAK, FROGSPAWN_STEP, FROGSPAWN_PLACE, FROGSPAWN_HIT, FROGSPAWN_FALL);
    public static final SoundType SOUND_TYPE_SCULK = new ForgeSoundType(
            1.0F, 1.0F, SCULK_BREAK, SCULK_STEP, SCULK_PLACE, SCULK_HIT, SCULK_FALL);
    public static final SoundType SOUND_TYPE_SCULK_VEIN = new ForgeSoundType(
            1.0F, 1.0F, SCULK_VEIN_BREAK, SCULK_VEIN_STEP, SCULK_VEIN_PLACE, SCULK_VEIN_HIT, SCULK_VEIN_FALL);
    public static final SoundType SOUND_TYPE_SCULK_CATALYST = new ForgeSoundType(
            1.0F, 1.0F, SCULK_CATALYST_BREAK, SCULK_CATALYST_STEP, SCULK_CATALYST_PLACE, SCULK_CATALYST_HIT, SCULK_CATALYST_FALL);
    public static final SoundType SOUND_TYPE_SCULK_SHRIEKER = new ForgeSoundType(
            1.0F, 1.0F, SCULK_SHRIEKER_BREAK, SCULK_SHRIEKER_STEP, SCULK_SHRIEKER_PLACE, SCULK_SHRIEKER_HIT, SCULK_SHRIEKER_FALL);
    public static final SoundType SOUND_TYPE_SCULK_SENSOR = new ForgeSoundType(
            1.0F, 1.0F, SCULK_SENSOR_BREAK, SCULK_SENSOR_STEP, SCULK_SENSOR_PLACE, SCULK_SENSOR_HIT, SCULK_SENSOR_FALL);

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> new SoundEvent(WildUpdateMod.id(name)));
    }

    private ModSounds() {
    }
}

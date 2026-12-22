package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.block.SoundType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID)
public final class ModSounds {
    private static final List<SoundEvent> ALL = new ArrayList<>();

    public static final SoundEvent MUD_BREAK = create("block.mud.break");
    public static final SoundEvent MUD_STEP = create("block.mud.step");
    public static final SoundEvent MUD_PLACE = create("block.mud.place");
    public static final SoundEvent MUD_HIT = create("block.mud.hit");
    public static final SoundEvent MUD_FALL = create("block.mud.fall");

    public static final SoundEvent PACKED_MUD_BREAK = create("block.packed_mud.break");
    public static final SoundEvent PACKED_MUD_STEP = create("block.packed_mud.step");
    public static final SoundEvent PACKED_MUD_PLACE = create("block.packed_mud.place");
    public static final SoundEvent PACKED_MUD_HIT = create("block.packed_mud.hit");
    public static final SoundEvent PACKED_MUD_FALL = create("block.packed_mud.fall");

    public static final SoundEvent MUD_BRICKS_BREAK = create("block.mud_bricks.break");
    public static final SoundEvent MUD_BRICKS_STEP = create("block.mud_bricks.step");
    public static final SoundEvent MUD_BRICKS_PLACE = create("block.mud_bricks.place");
    public static final SoundEvent MUD_BRICKS_HIT = create("block.mud_bricks.hit");
    public static final SoundEvent MUD_BRICKS_FALL = create("block.mud_bricks.fall");

    public static final SoundEvent MANGROVE_ROOTS_BREAK = create("block.mangrove_roots.break");
    public static final SoundEvent MANGROVE_ROOTS_STEP = create("block.mangrove_roots.step");
    public static final SoundEvent MANGROVE_ROOTS_PLACE = create("block.mangrove_roots.place");
    public static final SoundEvent MANGROVE_ROOTS_HIT = create("block.mangrove_roots.hit");
    public static final SoundEvent MANGROVE_ROOTS_FALL = create("block.mangrove_roots.fall");

    public static final SoundEvent MUDDY_MANGROVE_ROOTS_BREAK = create("block.muddy_mangrove_roots.break");
    public static final SoundEvent MUDDY_MANGROVE_ROOTS_STEP = create("block.muddy_mangrove_roots.step");
    public static final SoundEvent MUDDY_MANGROVE_ROOTS_PLACE = create("block.muddy_mangrove_roots.place");
    public static final SoundEvent MUDDY_MANGROVE_ROOTS_HIT = create("block.muddy_mangrove_roots.hit");
    public static final SoundEvent MUDDY_MANGROVE_ROOTS_FALL = create("block.muddy_mangrove_roots.fall");

    public static final SoundEvent FROGLIGHT_BREAK = create("block.froglight.break");
    public static final SoundEvent FROGLIGHT_STEP = create("block.froglight.step");
    public static final SoundEvent FROGLIGHT_PLACE = create("block.froglight.place");
    public static final SoundEvent FROGLIGHT_HIT = create("block.froglight.hit");
    public static final SoundEvent FROGLIGHT_FALL = create("block.froglight.fall");

    public static final SoundEvent MUSIC_DISC_5 = create("music_disc.5");
    public static final SoundEvent GOAT_HORN_SOUND_0 = create("item.goat_horn.sound.0");
    public static final SoundEvent GOAT_HORN_SOUND_1 = create("item.goat_horn.sound.1");
    public static final SoundEvent GOAT_HORN_SOUND_2 = create("item.goat_horn.sound.2");
    public static final SoundEvent GOAT_HORN_SOUND_3 = create("item.goat_horn.sound.3");
    public static final SoundEvent GOAT_HORN_SOUND_4 = create("item.goat_horn.sound.4");
    public static final SoundEvent GOAT_HORN_SOUND_5 = create("item.goat_horn.sound.5");
    public static final SoundEvent GOAT_HORN_SOUND_6 = create("item.goat_horn.sound.6");
    public static final SoundEvent GOAT_HORN_SOUND_7 = create("item.goat_horn.sound.7");
    public static final SoundEvent GOAT_HORN_BREAK = create("entity.goat.horn_break");

    public static final SoundEvent FROGSPAWN_BREAK = create("block.frogspawn.break");
    public static final SoundEvent FROGSPAWN_STEP = create("block.frogspawn.step");
    public static final SoundEvent FROGSPAWN_PLACE = create("block.frogspawn.place");
    public static final SoundEvent FROGSPAWN_HIT = create("block.frogspawn.hit");
    public static final SoundEvent FROGSPAWN_FALL = create("block.frogspawn.fall");
    public static final SoundEvent FROGSPAWN_HATCH = create("block.frogspawn.hatch");

    public static final SoundEvent FROG_AMBIENT = create("entity.frog.ambient");
    public static final SoundEvent FROG_DEATH = create("entity.frog.death");
    public static final SoundEvent FROG_EAT = create("entity.frog.eat");
    public static final SoundEvent FROG_HURT = create("entity.frog.hurt");
    public static final SoundEvent FROG_LAY_SPAWN = create("entity.frog.lay_spawn");
    public static final SoundEvent FROG_LONG_JUMP = create("entity.frog.long_jump");
    public static final SoundEvent FROG_STEP = create("entity.frog.step");
    public static final SoundEvent FROG_TONGUE = create("entity.frog.tongue");

    public static final SoundEvent TADPOLE_DEATH = create("entity.tadpole.death");
    public static final SoundEvent TADPOLE_FLOP = create("entity.tadpole.flop");
    public static final SoundEvent TADPOLE_GROW_UP = create("entity.tadpole.grow_up");
    public static final SoundEvent TADPOLE_HURT = create("entity.tadpole.hurt");
    public static final SoundEvent BUCKET_EMPTY_TADPOLE = create("item.bucket.empty_tadpole");
    public static final SoundEvent BUCKET_FILL_TADPOLE = create("item.bucket.fill_tadpole");

    public static final SoundEvent ALLAY_AMBIENT_WITH_ITEM = create("entity.allay.ambient_with_item");
    public static final SoundEvent ALLAY_AMBIENT_WITHOUT_ITEM = create("entity.allay.ambient_without_item");
    public static final SoundEvent ALLAY_DEATH = create("entity.allay.death");
    public static final SoundEvent ALLAY_HURT = create("entity.allay.hurt");
    public static final SoundEvent ALLAY_ITEM_GIVEN = create("entity.allay.item_given");
    public static final SoundEvent ALLAY_ITEM_TAKEN = create("entity.allay.item_taken");
    public static final SoundEvent ALLAY_ITEM_THROWN = create("entity.allay.item_thrown");

    public static final SoundEvent SCULK_BREAK = create("block.sculk.break");
    public static final SoundEvent SCULK_CHARGE = create("block.sculk.charge");
    public static final SoundEvent SCULK_FALL = create("block.sculk.fall");
    public static final SoundEvent SCULK_HIT = create("block.sculk.hit");
    public static final SoundEvent SCULK_PLACE = create("block.sculk.place");
    public static final SoundEvent SCULK_SPREAD = create("block.sculk.spread");
    public static final SoundEvent SCULK_STEP = create("block.sculk.step");

    public static final SoundEvent SCULK_VEIN_BREAK = create("block.sculk_vein.break");
    public static final SoundEvent SCULK_VEIN_FALL = create("block.sculk_vein.fall");
    public static final SoundEvent SCULK_VEIN_HIT = create("block.sculk_vein.hit");
    public static final SoundEvent SCULK_VEIN_PLACE = create("block.sculk_vein.place");
    public static final SoundEvent SCULK_VEIN_STEP = create("block.sculk_vein.step");

    public static final SoundEvent SCULK_CATALYST_BLOOM = create("block.sculk_catalyst.bloom");
    public static final SoundEvent SCULK_CATALYST_BREAK = create("block.sculk_catalyst.break");
    public static final SoundEvent SCULK_CATALYST_FALL = create("block.sculk_catalyst.fall");
    public static final SoundEvent SCULK_CATALYST_HIT = create("block.sculk_catalyst.hit");
    public static final SoundEvent SCULK_CATALYST_PLACE = create("block.sculk_catalyst.place");
    public static final SoundEvent SCULK_CATALYST_STEP = create("block.sculk_catalyst.step");

    public static final SoundEvent SCULK_SHRIEKER_BREAK = create("block.sculk_shrieker.break");
    public static final SoundEvent SCULK_SHRIEKER_FALL = create("block.sculk_shrieker.fall");
    public static final SoundEvent SCULK_SHRIEKER_HIT = create("block.sculk_shrieker.hit");
    public static final SoundEvent SCULK_SHRIEKER_PLACE = create("block.sculk_shrieker.place");
    public static final SoundEvent SCULK_SHRIEKER_SHRIEK = create("block.sculk_shrieker.shriek");
    public static final SoundEvent SCULK_SHRIEKER_STEP = create("block.sculk_shrieker.step");

    public static final SoundEvent SCULK_SENSOR_CLICKING = create("block.sculk_sensor.clicking");
    public static final SoundEvent SCULK_SENSOR_CLICKING_STOP = create("block.sculk_sensor.clicking_stop");
    public static final SoundEvent SCULK_SENSOR_BREAK = create("block.sculk_sensor.break");
    public static final SoundEvent SCULK_SENSOR_FALL = create("block.sculk_sensor.fall");
    public static final SoundEvent SCULK_SENSOR_HIT = create("block.sculk_sensor.hit");
    public static final SoundEvent SCULK_SENSOR_PLACE = create("block.sculk_sensor.place");
    public static final SoundEvent SCULK_SENSOR_STEP = create("block.sculk_sensor.step");

    public static final SoundEvent WARDEN_AGITATED = create("entity.warden.agitated");
    public static final SoundEvent WARDEN_AMBIENT = create("entity.warden.ambient");
    public static final SoundEvent WARDEN_ANGRY = create("entity.warden.angry");
    public static final SoundEvent WARDEN_ATTACK_IMPACT = create("entity.warden.attack_impact");
    public static final SoundEvent WARDEN_DEATH = create("entity.warden.death");
    public static final SoundEvent WARDEN_DIG = create("entity.warden.dig");
    public static final SoundEvent WARDEN_EMERGE = create("entity.warden.emerge");
    public static final SoundEvent WARDEN_HEARTBEAT = create("entity.warden.heartbeat");
    public static final SoundEvent WARDEN_HURT = create("entity.warden.hurt");
    public static final SoundEvent WARDEN_LISTENING = create("entity.warden.listening");
    public static final SoundEvent WARDEN_LISTENING_ANGRY = create("entity.warden.listening_angry");
    public static final SoundEvent WARDEN_NEARBY_CLOSE = create("entity.warden.nearby_close");
    public static final SoundEvent WARDEN_NEARBY_CLOSER = create("entity.warden.nearby_closer");
    public static final SoundEvent WARDEN_NEARBY_CLOSEST = create("entity.warden.nearby_closest");
    public static final SoundEvent WARDEN_ROAR = create("entity.warden.roar");
    public static final SoundEvent WARDEN_SNIFF = create("entity.warden.sniff");
    public static final SoundEvent WARDEN_SONIC_BOOM = create("entity.warden.sonic_boom");
    public static final SoundEvent WARDEN_SONIC_CHARGE = create("entity.warden.sonic_charge");
    public static final SoundEvent WARDEN_STEP = create("entity.warden.step");
    public static final SoundEvent WARDEN_TENDRIL_CLICKS = create("entity.warden.tendril_clicks");
    public static final SoundEvent PARROT_IMITATE_WARDEN = create("entity.parrot.imitate.warden");

    public static final SoundType SOUND_TYPE_MUD = new SoundType(1.0F, 1.0F, MUD_BREAK, MUD_STEP, MUD_PLACE, MUD_HIT, MUD_FALL);
    public static final SoundType SOUND_TYPE_PACKED_MUD = new SoundType(1.0F, 1.0F, PACKED_MUD_BREAK, PACKED_MUD_STEP, PACKED_MUD_PLACE, PACKED_MUD_HIT, PACKED_MUD_FALL);
    public static final SoundType SOUND_TYPE_MUD_BRICKS = new SoundType(1.0F, 1.0F, MUD_BRICKS_BREAK, MUD_BRICKS_STEP, MUD_BRICKS_PLACE, MUD_BRICKS_HIT, MUD_BRICKS_FALL);
    public static final SoundType SOUND_TYPE_MANGROVE_ROOTS = new SoundType(1.0F, 1.0F, MANGROVE_ROOTS_BREAK, MANGROVE_ROOTS_STEP, MANGROVE_ROOTS_PLACE, MANGROVE_ROOTS_HIT, MANGROVE_ROOTS_FALL);
    public static final SoundType SOUND_TYPE_MUDDY_MANGROVE_ROOTS = new SoundType(1.0F, 1.0F, MUDDY_MANGROVE_ROOTS_BREAK, MUDDY_MANGROVE_ROOTS_STEP, MUDDY_MANGROVE_ROOTS_PLACE, MUDDY_MANGROVE_ROOTS_HIT, MUDDY_MANGROVE_ROOTS_FALL);
    public static final SoundType SOUND_TYPE_FROGLIGHT = new SoundType(1.0F, 1.0F, FROGLIGHT_BREAK, FROGLIGHT_STEP, FROGLIGHT_PLACE, FROGLIGHT_HIT, FROGLIGHT_FALL);
    public static final SoundType SOUND_TYPE_FROGSPAWN = new SoundType(1.0F, 1.0F, FROGSPAWN_BREAK, FROGSPAWN_STEP, FROGSPAWN_PLACE, FROGSPAWN_HIT, FROGSPAWN_FALL);
    public static final SoundType SOUND_TYPE_SCULK = new SoundType(1.0F, 1.0F, SCULK_BREAK, SCULK_STEP, SCULK_PLACE, SCULK_HIT, SCULK_FALL);
    public static final SoundType SOUND_TYPE_SCULK_VEIN = new SoundType(1.0F, 1.0F, SCULK_VEIN_BREAK, SCULK_VEIN_STEP, SCULK_VEIN_PLACE, SCULK_VEIN_HIT, SCULK_VEIN_FALL);
    public static final SoundType SOUND_TYPE_SCULK_CATALYST = new SoundType(1.0F, 1.0F, SCULK_CATALYST_BREAK, SCULK_CATALYST_STEP, SCULK_CATALYST_PLACE, SCULK_CATALYST_HIT, SCULK_CATALYST_FALL);
    public static final SoundType SOUND_TYPE_SCULK_SHRIEKER = new SoundType(1.0F, 1.0F, SCULK_SHRIEKER_BREAK, SCULK_SHRIEKER_STEP, SCULK_SHRIEKER_PLACE, SCULK_SHRIEKER_HIT, SCULK_SHRIEKER_FALL);
    public static final SoundType SOUND_TYPE_SCULK_SENSOR = new SoundType(1.0F, 1.0F, SCULK_SENSOR_BREAK, SCULK_SENSOR_STEP, SCULK_SENSOR_PLACE, SCULK_SENSOR_HIT, SCULK_SENSOR_FALL);

    private static SoundEvent create(String name) {
        ResourceLocation loc = WildUpdateMod.id(name);
        SoundEvent evt = new SoundEvent(loc).setRegistryName(loc);
        ALL.add(evt);
        return evt;
    }

    @SubscribeEvent
    public static void onRegisterSounds(RegistryEvent.Register<SoundEvent> event) {
        for (SoundEvent s : ALL) {
            event.getRegistry().register(s);
        }
    }

    private ModSounds() {
    }
}

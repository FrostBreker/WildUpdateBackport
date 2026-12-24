package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The vibrations that 1.19 adds, with the comparator signal they give through a sculk sensor. */
@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModGameEvents {
    public static GameEvent TELEPORT;
    public static GameEvent NOTE_BLOCK_PLAY;
    public static GameEvent ITEM_INTERACT_FINISH;
    public static GameEvent INSTRUMENT_PLAY;

    private static final Object2IntMap<GameEvent> FREQUENCIES = new Object2IntOpenHashMap<>();

    /** Game events have no Forge registry, but every vanilla registry is open while Forge fills its own. */
    @SubscribeEvent
    public static void register(RegistryEvent.Register<Block> event) {
        TELEPORT = register("teleport", 5);
        NOTE_BLOCK_PLAY = register("note_block_play", 6);
        ITEM_INTERACT_FINISH = register("item_interact_finish", 14);
        INSTRUMENT_PLAY = register("instrument_play", 15);
    }

    private static GameEvent register(String name, int frequency) {
        GameEvent event = Registry.register(Registry.GAME_EVENT, WildUpdateMod.id(name), new GameEvent(name, GameEvent.DEFAULT_NOTIFICATION_RADIUS));
        FREQUENCIES.put(event, frequency);
        return event;
    }

    /** 0 for the events of 1.18.2, which the game already knows. */
    public static int frequency(GameEvent event) {
        return FREQUENCIES.getInt(event);
    }

    private ModGameEvents() {
    }
}

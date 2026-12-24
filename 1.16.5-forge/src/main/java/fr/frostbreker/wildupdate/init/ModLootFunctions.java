package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.loot.SetInstrumentLootFunction;
import net.minecraft.loot.LootFunctionType;
import net.minecraft.util.registry.Registry;

public final class ModLootFunctions {
    public static LootFunctionType SET_INSTRUMENT;

    public static void register() {
        SET_INSTRUMENT = Registry.register(
                Registry.LOOT_FUNCTION_TYPE,
                WildUpdateMod.id("set_instrument"),
                new LootFunctionType(new SetInstrumentLootFunction.Serializer())
        );
    }

    private ModLootFunctions() {
    }
}

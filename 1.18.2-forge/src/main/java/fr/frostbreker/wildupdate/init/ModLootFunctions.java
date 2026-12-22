package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.loot.SetInstrumentLootFunction;
import net.minecraft.core.Registry;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

public final class ModLootFunctions {
    public static LootItemFunctionType SET_INSTRUMENT;

    public static void register() {
        SET_INSTRUMENT = Registry.register(
                Registry.LOOT_FUNCTION_TYPE,
                WildUpdateMod.id("set_instrument"),
                new LootItemFunctionType(new SetInstrumentLootFunction.Serializer())
        );
    }

    private ModLootFunctions() {
    }
}

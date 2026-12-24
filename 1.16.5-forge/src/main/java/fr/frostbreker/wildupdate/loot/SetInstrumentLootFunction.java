package fr.frostbreker.wildupdate.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import fr.frostbreker.wildupdate.init.ModLootFunctions;
import fr.frostbreker.wildupdate.item.GoatHornInstrument;
import fr.frostbreker.wildupdate.item.GoatHornItem;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootFunction;
import net.minecraft.loot.LootFunctionType;
import net.minecraft.loot.conditions.ILootCondition;
import net.minecraft.util.JSONUtils;

public class SetInstrumentLootFunction extends LootFunction {
    private final String optionsTag;

    public SetInstrumentLootFunction(ILootCondition[] conditions, String optionsTag) {
        super(conditions);
        this.optionsTag = optionsTag;
    }

    @Override
    public LootFunctionType getType() {
        return ModLootFunctions.SET_INSTRUMENT;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        GoatHornInstrument inst;
        if (optionsTag.contains("screaming")) {
            inst = GoatHornInstrument.randomScreaming(context.getRandom());
        } else if (optionsTag.contains("regular")) {
            inst = GoatHornInstrument.randomRegular(context.getRandom());
        } else {
            inst = GoatHornInstrument.randomAny(context.getRandom());
        }
        GoatHornItem.setInstrument(stack, inst);
        return stack;
    }

    public static LootFunction.Builder<?> setInstrumentOptions(String optionsTag) {
        return simpleBuilder(conditions -> new SetInstrumentLootFunction(conditions, optionsTag));
    }

    public static class Serializer extends LootFunction.Serializer<SetInstrumentLootFunction> {
        @Override
        public void serialize(JsonObject json, SetInstrumentLootFunction value, JsonSerializationContext ctx) {
            super.serialize(json, value, ctx);
            json.addProperty("options", value.optionsTag);
        }

        @Override
        public SetInstrumentLootFunction deserialize(JsonObject json, JsonDeserializationContext ctx, ILootCondition[] conditions) {
            String options = JSONUtils.getAsString(json, "options", "#minecraft:regular_goat_horns");
            return new SetInstrumentLootFunction(conditions, options);
        }
    }
}

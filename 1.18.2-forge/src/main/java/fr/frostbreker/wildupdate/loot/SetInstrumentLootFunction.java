package fr.frostbreker.wildupdate.loot;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import fr.frostbreker.wildupdate.init.ModLootFunctions;
import fr.frostbreker.wildupdate.item.GoatHornInstrument;
import fr.frostbreker.wildupdate.item.GoatHornItem;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

public class SetInstrumentLootFunction extends LootItemConditionalFunction {
    private final String optionsTag;

    public SetInstrumentLootFunction(LootItemCondition[] conditions, String optionsTag) {
        super(conditions);
        this.optionsTag = optionsTag;
    }

    @Override
    public LootItemFunctionType getType() {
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

    public static LootItemConditionalFunction.Builder<?> setInstrumentOptions(String optionsTag) {
        return simpleBuilder(conditions -> new SetInstrumentLootFunction(conditions, optionsTag));
    }

    public static class Serializer extends LootItemConditionalFunction.Serializer<SetInstrumentLootFunction> {
        @Override
        public void serialize(JsonObject json, SetInstrumentLootFunction value, JsonSerializationContext ctx) {
            super.serialize(json, value, ctx);
            json.addProperty("options", value.optionsTag);
        }

        @Override
        public SetInstrumentLootFunction deserialize(JsonObject json, JsonDeserializationContext ctx, LootItemCondition[] conditions) {
            String options = GsonHelper.getAsString(json, "options", "#minecraft:regular_goat_horns");
            return new SetInstrumentLootFunction(conditions, options);
        }
    }
}

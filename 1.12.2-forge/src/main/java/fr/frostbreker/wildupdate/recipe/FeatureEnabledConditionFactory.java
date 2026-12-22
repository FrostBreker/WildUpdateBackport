package fr.frostbreker.wildupdate.recipe;

import com.google.gson.JsonObject;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import net.minecraft.util.JsonUtils;
import net.minecraftforge.common.crafting.IConditionFactory;
import net.minecraftforge.common.crafting.JsonContext;

import java.util.function.BooleanSupplier;

public class FeatureEnabledConditionFactory implements IConditionFactory {
    @Override
    public BooleanSupplier parse(JsonContext context, JsonObject json) {
        String feature = JsonUtils.getString(json, "feature");
        return () -> BackportCapabilities.isFeatureEnabled(feature);
    }
}

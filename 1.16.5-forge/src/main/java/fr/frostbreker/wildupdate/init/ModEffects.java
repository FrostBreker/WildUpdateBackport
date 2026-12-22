package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.effect.DarknessMobEffect;
import net.minecraft.potion.Effect;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModEffects {
    public static final DeferredRegister<Effect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.POTIONS, WildUpdateMod.MOD_ID);

    public static final RegistryObject<Effect> DARKNESS =
            MOB_EFFECTS.register("darkness", DarknessMobEffect::new);

    private ModEffects() {
    }
}

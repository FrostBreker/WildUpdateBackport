package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, WildUpdateMod.MOD_ID);

    public static final RegistryObject<SimpleParticleType> SCULK_SOUL =
            PARTICLES.register("sculk_soul", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> SCULK_CHARGE =
            PARTICLES.register("sculk_charge", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> SCULK_CHARGE_POP =
            PARTICLES.register("sculk_charge_pop", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> SHRIEK =
            PARTICLES.register("shriek", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> SONIC_BOOM =
            PARTICLES.register("sonic_boom", () -> new SimpleParticleType(true));

    private ModParticles() {
    }
}

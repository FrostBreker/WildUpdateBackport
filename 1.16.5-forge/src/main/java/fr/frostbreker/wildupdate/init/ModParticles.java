package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.particles.BasicParticleType;
import net.minecraft.particles.ParticleType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, WildUpdateMod.MOD_ID);

    public static final RegistryObject<BasicParticleType> SCULK_SOUL =
            PARTICLES.register("sculk_soul", () -> new BasicParticleType(false));

    public static final RegistryObject<BasicParticleType> SCULK_CHARGE =
            PARTICLES.register("sculk_charge", () -> new BasicParticleType(true));

    public static final RegistryObject<BasicParticleType> SCULK_CHARGE_POP =
            PARTICLES.register("sculk_charge_pop", () -> new BasicParticleType(true));

    public static final RegistryObject<BasicParticleType> SHRIEK =
            PARTICLES.register("shriek", () -> new BasicParticleType(false));

    public static final RegistryObject<BasicParticleType> SONIC_BOOM =
            PARTICLES.register("sonic_boom", () -> new BasicParticleType(true));

    /** A sound on its way to a sculk sensor, a shrieker, a warden or an allay. */
    public static final RegistryObject<BasicParticleType> VIBRATION =
            PARTICLES.register("vibration", () -> new BasicParticleType(true));

    private ModParticles() {
    }
}

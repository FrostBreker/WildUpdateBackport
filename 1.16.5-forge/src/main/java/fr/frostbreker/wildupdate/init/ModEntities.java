package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.WildBoatEntity;
import fr.frostbreker.wildupdate.entity.WildChestBoatEntity;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITIES, WildUpdateMod.MOD_ID);

    public static final RegistryObject<EntityType<WildBoatEntity>> BOAT = ENTITIES.register("boat", () ->
            EntityType.Builder.<WildBoatEntity>of(WildBoatEntity::new, EntityClassification.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .build(WildUpdateMod.id("boat").toString()));

    public static final RegistryObject<EntityType<WildChestBoatEntity>> CHEST_BOAT = ENTITIES.register("chest_boat", () ->
            EntityType.Builder.<WildChestBoatEntity>of(WildChestBoatEntity::new, EntityClassification.MISC)
                    .sized(1.375F, 0.5625F)
                    .clientTrackingRange(10)
                    .build(WildUpdateMod.id("chest_boat").toString()));

    public static final RegistryObject<EntityType<FrogEntity>> FROG = ENTITIES.register("frog", () ->
            EntityType.Builder.of(FrogEntity::new, EntityClassification.CREATURE)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(10)
                    .build(WildUpdateMod.id("frog").toString()));

    public static final RegistryObject<EntityType<TadpoleEntity>> TADPOLE = ENTITIES.register("tadpole", () ->
            EntityType.Builder.of(TadpoleEntity::new, EntityClassification.WATER_CREATURE)
                    .sized(0.4F, 0.3F)
                    .clientTrackingRange(10)
                    .build(WildUpdateMod.id("tadpole").toString()));

    public static final RegistryObject<EntityType<AllayEntity>> ALLAY = ENTITIES.register("allay", () ->
            EntityType.Builder.of(AllayEntity::new, EntityClassification.CREATURE)
                    .sized(0.35F, 0.6F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build(WildUpdateMod.id("allay").toString()));

    public static final RegistryObject<EntityType<WardenEntity>> WARDEN = ENTITIES.register("warden", () ->
            EntityType.Builder.of(WardenEntity::new, EntityClassification.MONSTER)
                    .sized(0.9F, 2.9F)
                    .clientTrackingRange(16)
                    .fireImmune()
                    .build(WildUpdateMod.id("warden").toString()));

    private ModEntities() {
    }
}

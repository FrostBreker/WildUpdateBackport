package fr.frostbreker.wildupdate;

import fr.frostbreker.wildupdate.item.WaterBottleDispenseBehavior;
import net.minecraft.world.item.Items;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.frostbackport.api.WoodTypeApi;
import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.block.SculkShriekerBlockEntity;
import fr.frostbreker.wildupdate.command.WildCommands;
import fr.frostbreker.wildupdate.config.WildClientConfig;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import fr.frostbreker.wildupdate.event.WildBlockEvents;
import fr.frostbreker.wildupdate.event.WildEntityEvents;
import fr.frostbreker.wildupdate.event.WildPlayerEvents;
import fr.frostbreker.wildupdate.event.WildSculkEvents;
import fr.frostbreker.wildupdate.init.ModBlockEntities;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModEffects;
import fr.frostbreker.wildupdate.init.ModEnchantments;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModFeatures;
import fr.frostbreker.wildupdate.init.ModGameRules;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.init.ModLootFunctions;
import fr.frostbreker.wildupdate.init.ModParticles;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModStructures;
import fr.frostbreker.wildupdate.item.WildBoatDispenseBehavior;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.world.ModConfiguredFeatures;
import fr.frostbreker.wildupdate.world.ModPlacedFeatures;
import fr.frostbreker.wildupdate.world.biome.ModBiomes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(WildUpdateMod.MOD_ID)
public class WildUpdateMod {
    public static final String MOD_ID = "wildupdate";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public static final String FEATURE_WARDEN = "wildupdate:warden";
    public static final String FEATURE_ALLAY = "wildupdate:allay";
    public static final String FEATURE_FROG = "wildupdate:frog";
    public static final String FEATURE_MANGROVE_SWAMP = "wildupdate:mangrove_swamp";
    public static final String FEATURE_DEEP_DARK = "wildupdate:deep_dark";
    public static final String FEATURE_ANCIENT_CITY = "wildupdate:ancient_city";
    public static final String FEATURE_SCULK = "wildupdate:sculk";

    public static final WoodTypeApi.WoodEntry MANGROVE_WOOD = WoodTypeApi.registerWood(MOD_ID, "mangrove");

    public WildUpdateMod() {
        registerFeatures();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModSounds.SOUND_EVENTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModEffects.MOB_EFFECTS.register(modBus);
        ModEnchantments.ENCHANTMENTS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModFeatures.FEATURES.register(modBus);
        ModConfiguredFeatures.CONFIGURED_FEATURES.register(modBus);
        ModPlacedFeatures.PLACED_FEATURES.register(modBus);
        ModBiomes.BIOMES.register(modBus);
        ModStructures.STRUCTURES.register(modBus);

        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, WildClientConfig.SPEC);

        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onEntityAttributes);

        MinecraftForge.EVENT_BUS.register(new WildBlockEvents());
        MinecraftForge.EVENT_BUS.register(new WildPlayerEvents());
        MinecraftForge.EVENT_BUS.register(new WildEntityEvents());
        MinecraftForge.EVENT_BUS.register(new WildSculkEvents());
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> WildCommands.register(e.getDispatcher()));
    }

    private void registerFeatures() {
        BackportCapabilities.registerFeature(FEATURE_WARDEN);
        BackportCapabilities.registerFeature(FEATURE_ALLAY);
        BackportCapabilities.registerFeature(FEATURE_FROG);
        BackportCapabilities.registerFeature(FEATURE_MANGROVE_SWAMP);
        BackportCapabilities.registerFeature(FEATURE_DEEP_DARK);
        BackportCapabilities.registerFeature(FEATURE_ANCIENT_CITY);
        BackportCapabilities.registerFeature(FEATURE_SCULK);

        BackportCapabilities.bindEntity(FEATURE_FROG, id("frog"));
        BackportCapabilities.bindEntity(FEATURE_FROG, id("tadpole"));
        BackportCapabilities.bindEntity(FEATURE_ALLAY, id("allay"));
        BackportCapabilities.bindEntity(FEATURE_WARDEN, id("warden"));
    }

    private void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.FROG.get(), FrogEntity.createAttributes().build());
        event.put(ModEntities.TADPOLE.get(), TadpoleEntity.createAttributes().build());
        event.put(ModEntities.ALLAY.get(), AllayEntity.createAttributes().build());
        event.put(ModEntities.WARDEN.get(), WardenEntity.createAttributes().build());
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            // Register potted mangrove propagule into vanilla FlowerPotBlock
            ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(
                    id("mangrove_propagule"),
                    ModBlocks.POTTED_MANGROVE_PROPAGULE
            );

            // Register compostables (0.3F as in vanilla 1.19)
            ComposterBlock.COMPOSTABLES.put(ModItems.MANGROVE_LEAVES.get(), 0.3F);
            ComposterBlock.COMPOSTABLES.put(ModItems.MANGROVE_PROPAGULE.get(), 0.3F);
            ComposterBlock.COMPOSTABLES.put(ModItems.MANGROVE_ROOTS.get(), 0.3F);

            // Network, GameRules, CriteriaTriggers & Loot functions
            WildNetwork.register();
            ModGameRules.register();
            ModCriteriaTriggers.register();
            ModLootFunctions.register();

            // Parrot imitates Warden (PLAN 09 §3)
            registerParrotWardenImitation();

            // Warden hooks for Shrieker & WardenSpawnTracker
            WardenSpawnTracker.WARDEN_CHECK = e -> e instanceof WardenEntity;
            SculkShriekerBlockEntity.WARDEN_SUMMONER = WardenEntity::trySummonWarden;

            // Boat dispenser behaviors
            DispenserBlock.registerBehavior(ModItems.MANGROVE_BOAT.get(), new WildBoatDispenseBehavior("mangrove", false));
            DispenserBlock.registerBehavior(ModItems.OAK_CHEST_BOAT.get(), new WildBoatDispenseBehavior("oak", true));
            DispenserBlock.registerBehavior(ModItems.SPRUCE_CHEST_BOAT.get(), new WildBoatDispenseBehavior("spruce", true));
            DispenserBlock.registerBehavior(ModItems.BIRCH_CHEST_BOAT.get(), new WildBoatDispenseBehavior("birch", true));
            DispenserBlock.registerBehavior(ModItems.JUNGLE_CHEST_BOAT.get(), new WildBoatDispenseBehavior("jungle", true));
            DispenserBlock.registerBehavior(ModItems.ACACIA_CHEST_BOAT.get(), new WildBoatDispenseBehavior("acacia", true));
            DispenserBlock.registerBehavior(ModItems.DARK_OAK_CHEST_BOAT.get(), new WildBoatDispenseBehavior("dark_oak", true));
            DispenserBlock.registerBehavior(ModItems.MANGROVE_CHEST_BOAT.get(), new WildBoatDispenseBehavior("mangrove", true));

            // A dispenser pours a water bottle on dirt to make mud
            DispenserBlock.registerBehavior(Items.POTION, new WaterBottleDispenseBehavior());

            // Spawn placements
            SpawnPlacements.register(
                    ModEntities.FROG.get(),
                    SpawnPlacements.Type.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    FrogEntity::checkFrogSpawnRules
            );
        });
    }

    @SuppressWarnings("unchecked")
    private static void registerParrotWardenImitation() {
        try {
            for (var field : net.minecraft.world.entity.animal.Parrot.class.getDeclaredFields()) {
                if (java.util.Map.class.isAssignableFrom(field.getType()) && java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    java.util.Map<net.minecraft.world.entity.EntityType<?>, net.minecraft.sounds.SoundEvent> map =
                            (java.util.Map<net.minecraft.world.entity.EntityType<?>, net.minecraft.sounds.SoundEvent>) field.get(null);
                    map.put(ModEntities.WARDEN.get(), ModSounds.PARROT_IMITATE_WARDEN.get());
                    break;
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Could not register Parrot imitation for Warden", e);
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}

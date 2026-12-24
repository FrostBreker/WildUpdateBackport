package fr.frostbreker.wildupdate;

import fr.frostbreker.wildupdate.init.ModLootFunctions;
import fr.frostbreker.wildupdate.item.WaterBottleDispenseBehavior;
import net.minecraft.item.Items;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.frostbackport.api.WoodTypeApi;
import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.block.SculkShriekerTileEntity;
import fr.frostbreker.wildupdate.command.WildCommands;
import fr.frostbreker.wildupdate.config.WildClientConfig;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import fr.frostbreker.wildupdate.world.biome.ModBiomes;
import fr.frostbreker.wildupdate.event.WildBlockEvents;
import fr.frostbreker.wildupdate.event.WildEntityEvents;
import fr.frostbreker.wildupdate.event.WildPlayerEvents;
import fr.frostbreker.wildupdate.event.WildSculkEvents;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModEffects;
import fr.frostbreker.wildupdate.init.ModEnchantments;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModGameRules;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.init.ModParticles;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTags;
import fr.frostbreker.wildupdate.init.ModTileEntities;
import fr.frostbreker.wildupdate.init.ModWorldGen;
import fr.frostbreker.wildupdate.item.WildBoatDispenseBehavior;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.block.Blocks;
import net.minecraft.block.ComposterBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.FlowerPotBlock;
import net.minecraft.entity.EntitySpawnPlacementRegistry;
import net.minecraft.entity.passive.ParrotEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.gen.Heightmap;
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
        ModTags.Blocks.init();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModSounds.SOUND_EVENTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModTileEntities.TILE_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        ModEffects.MOB_EFFECTS.register(modBus);
        ModEnchantments.ENCHANTMENTS.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModBiomes.BIOMES.register(modBus);
        ModWorldGen.FEATURES.register(modBus);
        ModWorldGen.STRUCTURES.register(modBus);

        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, WildClientConfig.SPEC);

        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onEntityAttributes);

        MinecraftForge.EVENT_BUS.register(new WildBlockEvents());
        MinecraftForge.EVENT_BUS.register(new WildPlayerEvents());
        MinecraftForge.EVENT_BUS.register(new WildEntityEvents());
        MinecraftForge.EVENT_BUS.register(new WildSculkEvents());
        MinecraftForge.EVENT_BUS.register(new ModWorldGen());
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> WildCommands.register(e.getDispatcher()));
    }

    private void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.FROG.get(), FrogEntity.createAttributes().build());
        event.put(ModEntities.TADPOLE.get(), TadpoleEntity.createAttributes().build());
        event.put(ModEntities.ALLAY.get(), AllayEntity.createAttributes().build());
        event.put(ModEntities.WARDEN.get(), WardenEntity.createAttributes().build());
    }

    private void registerFeatures() {
        BackportCapabilities.registerFeature(FEATURE_WARDEN);
        BackportCapabilities.registerFeature(FEATURE_ALLAY);
        BackportCapabilities.registerFeature(FEATURE_FROG);
        BackportCapabilities.registerFeature(FEATURE_MANGROVE_SWAMP);
        BackportCapabilities.registerFeature(FEATURE_DEEP_DARK);
        BackportCapabilities.registerFeature(FEATURE_ANCIENT_CITY);
        BackportCapabilities.registerFeature(FEATURE_SCULK);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(
                    id("mangrove_propagule"),
                    ModBlocks.POTTED_MANGROVE_PROPAGULE
            );

            ComposterBlock.COMPOSTABLES.put(ModItems.MANGROVE_LEAVES.get(), 0.3F);
            ComposterBlock.COMPOSTABLES.put(ModItems.MANGROVE_PROPAGULE.get(), 0.3F);
            ComposterBlock.COMPOSTABLES.put(ModItems.MANGROVE_ROOTS.get(), 0.3F);

            WildNetwork.register();
            ModGameRules.register();
            ModLootFunctions.register();
            ModCriteriaTriggers.register();
            ModBiomes.setupBiomes();
            ModWorldGen.setupWorldGen();
            SculkShriekerTileEntity.WARDEN_SUMMONER = WardenEntity::trySummonWarden;
            WardenSpawnTracker.WARDEN_CHECK = e -> e instanceof WardenEntity;
            registerParrotImitation();
            DispenserBlock.registerBehavior(Items.POTION, new WaterBottleDispenseBehavior());
            DispenserBlock.registerBehavior(ModItems.MANGROVE_BOAT.get(), new WildBoatDispenseBehavior("mangrove", false));
            DispenserBlock.registerBehavior(ModItems.OAK_CHEST_BOAT.get(), new WildBoatDispenseBehavior("oak", true));
            DispenserBlock.registerBehavior(ModItems.SPRUCE_CHEST_BOAT.get(), new WildBoatDispenseBehavior("spruce", true));
            DispenserBlock.registerBehavior(ModItems.BIRCH_CHEST_BOAT.get(), new WildBoatDispenseBehavior("birch", true));
            DispenserBlock.registerBehavior(ModItems.JUNGLE_CHEST_BOAT.get(), new WildBoatDispenseBehavior("jungle", true));
            DispenserBlock.registerBehavior(ModItems.ACACIA_CHEST_BOAT.get(), new WildBoatDispenseBehavior("acacia", true));
            DispenserBlock.registerBehavior(ModItems.DARK_OAK_CHEST_BOAT.get(), new WildBoatDispenseBehavior("dark_oak", true));
            DispenserBlock.registerBehavior(ModItems.MANGROVE_CHEST_BOAT.get(), new WildBoatDispenseBehavior("mangrove", true));

            EntitySpawnPlacementRegistry.register(
                    ModEntities.FROG.get(),
                    EntitySpawnPlacementRegistry.PlacementType.ON_GROUND,
                    Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                    FrogEntity::checkFrogSpawnRules
            );
        });
    }

    @SuppressWarnings("unchecked")
    private static void registerParrotImitation() {
        try {
            for (java.lang.reflect.Field f : ParrotEntity.class.getDeclaredFields()) {
                if (java.util.Map.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    java.util.Map<Object, SoundEvent> map = (java.util.Map<Object, SoundEvent>) f.get(null);
                    if (map != null) {
                        map.put(ModEntities.WARDEN.get(), ModSounds.PARROT_IMITATE_WARDEN.get());
                        break;
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Could not register Parrot Warden imitation sound", e);
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}

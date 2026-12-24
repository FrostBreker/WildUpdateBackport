package fr.frostbreker.wildupdate.client;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.particle.VibrationParticle;
import fr.frostbreker.wildupdate.client.particle.WildParticlesClient;
import fr.frostbreker.wildupdate.client.renderer.AllayRenderer;
import fr.frostbreker.wildupdate.client.renderer.FrogRenderer;
import fr.frostbreker.wildupdate.client.renderer.TadpoleRenderer;
import fr.frostbreker.wildupdate.client.renderer.WardenRenderer;
import fr.frostbreker.wildupdate.client.renderer.WildBoatRenderer;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.init.ModParticles;
import fr.frostbreker.wildupdate.init.ModTileEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.client.renderer.tileentity.SignTileEntityRenderer;
import net.minecraft.item.ItemModelsProperties;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.BiomeColors;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ParticleFactoryRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WildClientSetup {
    private static final int MANGROVE_FOLIAGE_COLOR = 9285927;

    private WildClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Entity renderers are registered during the event itself: Forge 36 builds the renderers before the
        // enqueued work runs, so a renderer registered in enqueueWork is never used (null renderer, crash on sight).
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.BOAT.get(), mgr -> new WildBoatRenderer(mgr, false));
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.CHEST_BOAT.get(), mgr -> new WildBoatRenderer(mgr, true));
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.FROG.get(), FrogRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.TADPOLE.get(), TadpoleRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.ALLAY.get(), AllayRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.WARDEN.get(), WardenRenderer::new);
        event.enqueueWork(() -> {
            RenderTypeLookup.setRenderLayer(ModBlocks.MANGROVE_LEAVES.get(), RenderType.cutoutMipped());
            RenderTypeLookup.setRenderLayer(ModBlocks.MANGROVE_ROOTS.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(ModBlocks.MANGROVE_PROPAGULE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(ModBlocks.POTTED_MANGROVE_PROPAGULE.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(ModBlocks.MANGROVE_DOOR.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(ModBlocks.MANGROVE_TRAPDOOR.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(ModBlocks.FROGSPAWN.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(ModBlocks.SCULK_VEIN.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(ModBlocks.SCULK_SHRIEKER.get(), RenderType.cutout());
            RenderTypeLookup.setRenderLayer(ModBlocks.SCULK_SENSOR.get(), RenderType.cutout());

            ClientRegistry.bindTileEntityRenderer(ModTileEntities.SIGN.get(), SignTileEntityRenderer::new);

            ItemModelsProperties.register(
                    ModItems.GOAT_HORN.get(),
                    new ResourceLocation("tooting"),
                    (stack, level, entity) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
            );
            ItemModelsProperties.register(
                    ModItems.RECOVERY_COMPASS.get(),
                    new ResourceLocation("angle"),
                    new RecoveryCompassProperty()
            );

        });
    }

    @SubscribeEvent
    public static void onParticleFactoryRegister(ParticleFactoryRegisterEvent event) {
        ParticleManager pm = Minecraft.getInstance().particleEngine;
        pm.register(ModParticles.SCULK_SOUL.get(), WildParticlesClient.SculkSoulParticle.Provider::new);
        pm.register(ModParticles.SCULK_CHARGE.get(), WildParticlesClient.SculkChargeParticle.Provider::new);
        pm.register(ModParticles.SCULK_CHARGE_POP.get(), WildParticlesClient.SculkChargePopParticle.Provider::new);
        pm.register(ModParticles.SHRIEK.get(), WildParticlesClient.ShriekParticle.Provider::new);
        pm.register(ModParticles.VIBRATION.get(), VibrationParticle.Provider::new);
        pm.register(ModParticles.SONIC_BOOM.get(), WildParticlesClient.SonicBoomParticle.Provider::new);
    }

    @SubscribeEvent
    public static void onBlockColors(ColorHandlerEvent.Block event) {
        event.getBlockColors().register(
                (state, level, pos, tintIndex) ->
                        level != null && pos != null
                                ? BiomeColors.getAverageFoliageColor(level, pos)
                                : MANGROVE_FOLIAGE_COLOR,
                ModBlocks.MANGROVE_LEAVES.get()
        );
    }

    @SubscribeEvent
    public static void onItemColors(ColorHandlerEvent.Item event) {
        event.getItemColors().register(
                (stack, tintIndex) -> MANGROVE_FOLIAGE_COLOR,
                ModItems.MANGROVE_LEAVES.get()
        );
        event.getItemColors().register(
                (stack, tintIndex) -> ((SpawnEggItem) stack.getItem()).getColor(tintIndex),
                ModItems.FROG_SPAWN_EGG.get(),
                ModItems.TADPOLE_SPAWN_EGG.get(),
                ModItems.ALLAY_SPAWN_EGG.get(),
                ModItems.WARDEN_SPAWN_EGG.get()
        );
    }
}

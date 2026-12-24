package fr.frostbreker.wildupdate.client;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.AllayModel;
import fr.frostbreker.wildupdate.client.model.FrogModel;
import fr.frostbreker.wildupdate.client.model.TadpoleModel;
import fr.frostbreker.wildupdate.client.model.WardenModel;
import fr.frostbreker.wildupdate.client.model.WildChestBoatModel;
import fr.frostbreker.wildupdate.client.particle.WildParticlesClient;
import fr.frostbreker.wildupdate.client.renderer.AllayRenderer;
import fr.frostbreker.wildupdate.client.renderer.FrogRenderer;
import fr.frostbreker.wildupdate.client.renderer.TadpoleRenderer;
import fr.frostbreker.wildupdate.client.renderer.WardenRenderer;
import fr.frostbreker.wildupdate.client.renderer.WildBoatRenderer;
import fr.frostbreker.wildupdate.init.ModBlockEntities;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.init.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ParticleFactoryRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WildClientSetup {
    // Default mangrove foliage color from vanilla 1.19 FoliageColor.getMangroveColor() = 9285927 (0x8DB127)
    private static final int MANGROVE_FOLIAGE_COLOR = 9285927;

    private WildClientSetup() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MANGROVE_LEAVES.get(), RenderType.cutoutMipped());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MANGROVE_ROOTS.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MANGROVE_PROPAGULE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.POTTED_MANGROVE_PROPAGULE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MANGROVE_DOOR.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.MANGROVE_TRAPDOOR.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.FROGSPAWN.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SCULK_VEIN.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SCULK_SHRIEKER.get(), RenderType.cutout());

            BlockEntityRenderers.register(ModBlockEntities.SIGN.get(), SignRenderer::new);

            ItemProperties.register(
                    ModItems.GOAT_HORN.get(),
                    new ResourceLocation("tooting"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
            );
            ItemProperties.register(
                    ModItems.RECOVERY_COMPASS.get(),
                    new ResourceLocation("angle"),
                    new RecoveryCompassProperty()
            );
        });
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BOAT.get(), ctx -> new WildBoatRenderer(ctx, false));
        event.registerEntityRenderer(ModEntities.CHEST_BOAT.get(), ctx -> new WildBoatRenderer(ctx, true));
        event.registerEntityRenderer(ModEntities.FROG.get(), FrogRenderer::new);
        event.registerEntityRenderer(ModEntities.TADPOLE.get(), TadpoleRenderer::new);
        event.registerEntityRenderer(ModEntities.ALLAY.get(), AllayRenderer::new);
        event.registerEntityRenderer(ModEntities.WARDEN.get(), WardenRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WildChestBoatModel.CHEST_BOAT_LAYER, WildChestBoatModel::createChestBoatLayer);
        event.registerLayerDefinition(FrogModel.LAYER_LOCATION, FrogModel::createBodyLayer);
        event.registerLayerDefinition(TadpoleModel.LAYER_LOCATION, TadpoleModel::createBodyLayer);
        event.registerLayerDefinition(AllayModel.LAYER_LOCATION, AllayModel::createBodyLayer);
        event.registerLayerDefinition(WardenModel.LAYER_LOCATION, WardenModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterParticles(ParticleFactoryRegisterEvent event) {
        var engine = Minecraft.getInstance().particleEngine;
        engine.register(ModParticles.SCULK_SOUL.get(), WildParticlesClient.SculkSoulParticle.Provider::new);
        engine.register(ModParticles.SCULK_CHARGE.get(), WildParticlesClient.SculkChargeParticle.Provider::new);
        engine.register(ModParticles.SCULK_CHARGE_POP.get(), WildParticlesClient.SculkChargePopParticle.Provider::new);
        engine.register(ModParticles.SHRIEK.get(), WildParticlesClient.ShriekParticle.Provider::new);
        engine.register(ModParticles.SONIC_BOOM.get(), WildParticlesClient.SonicBoomParticle.Provider::new);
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
    }
}

package fr.frostbreker.wildupdate.proxy;

import fr.frostbreker.wildupdate.client.WildClientEvents;
import fr.frostbreker.wildupdate.client.renderer.RenderAllay;
import fr.frostbreker.wildupdate.client.renderer.RenderFrog;
import fr.frostbreker.wildupdate.client.renderer.RenderTadpole;
import fr.frostbreker.wildupdate.client.renderer.RenderWarden;
import fr.frostbreker.wildupdate.client.renderer.RenderWildBoat;
import fr.frostbreker.wildupdate.entity.EntityAllay;
import fr.frostbreker.wildupdate.entity.EntityFrog;
import fr.frostbreker.wildupdate.entity.EntityTadpole;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import fr.frostbreker.wildupdate.entity.EntityWildBoat;
import fr.frostbreker.wildupdate.entity.EntityWildChestBoat;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.biome.BiomeColorHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {
    private static final int MANGROVE_FOLIAGE_COLOR = 9285927;

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        RenderingRegistry.registerEntityRenderingHandler(EntityWildBoat.class, manager -> new RenderWildBoat(manager, false));
        RenderingRegistry.registerEntityRenderingHandler(EntityWildChestBoat.class, manager -> new RenderWildBoat(manager, true));
        RenderingRegistry.registerEntityRenderingHandler(EntityFrog.class, RenderFrog::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityTadpole.class, RenderTadpole::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityAllay.class, RenderAllay::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityWarden.class, RenderWarden::new);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        MinecraftForge.EVENT_BUS.register(new WildClientEvents());
        fr.frostbreker.wildupdate.network.WildNetwork.CLIENT_LEVEL_EVENT_HANDLER = (type, pos) -> {
            Minecraft m = Minecraft.getMinecraft();
            if (m.world == null) return;
            for (int i = 0; i < 12; i++) {
                m.world.spawnParticle(
                        type == fr.frostbreker.wildupdate.network.WildNetwork.PacketLevelEvent.EVENT_SCULK_SHRIEK
                                ? net.minecraft.util.EnumParticleTypes.SPELL_WITCH
                                : net.minecraft.util.EnumParticleTypes.PORTAL,
                        pos.getX() + 0.5D + (m.world.rand.nextDouble() - 0.5D) * 0.8D,
                        pos.getY() + 0.8D,
                        pos.getZ() + 0.5D + (m.world.rand.nextDouble() - 0.5D) * 0.8D,
                        0.0D, 0.1D, 0.0D
                );
            }
        };
        Minecraft mc = Minecraft.getMinecraft();
        mc.getBlockColors().registerBlockColorHandler(
                (state, worldIn, pos, tintIndex) -> worldIn != null && pos != null
                        ? BiomeColorHelper.getFoliageColorAtPos(worldIn, pos)
                        : MANGROVE_FOLIAGE_COLOR,
                ModBlocks.MANGROVE_LEAVES
        );
        mc.getItemColors().registerItemColorHandler(
                (stack, tintIndex) -> MANGROVE_FOLIAGE_COLOR,
                ModBlocks.MANGROVE_LEAVES
        );
    }
}

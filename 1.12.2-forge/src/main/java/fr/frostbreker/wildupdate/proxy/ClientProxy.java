package fr.frostbreker.wildupdate.proxy;

import fr.frostbreker.wildupdate.client.renderer.MangroveSignRenderer;
import fr.frostbreker.wildupdate.block.MangroveSign;
import net.minecraftforge.fml.client.registry.ClientRegistry;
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
import fr.frostbreker.wildupdate.client.ClientLastDeathData;
import fr.frostbreker.wildupdate.client.WildParticles;
import fr.frostbreker.wildupdate.entity.GoatHorns;
import fr.frostbreker.wildupdate.util.WildParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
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
        // Before the textures are loaded, for the sprites of the particles
        MinecraftForge.EVENT_BUS.register(new WildClientEvents());
        RenderingRegistry.registerEntityRenderingHandler(EntityWildBoat.class, manager -> new RenderWildBoat(manager, false));
        RenderingRegistry.registerEntityRenderingHandler(EntityWildChestBoat.class, manager -> new RenderWildBoat(manager, true));
        ClientRegistry.bindTileEntitySpecialRenderer(MangroveSign.Tile.class, new MangroveSignRenderer());
        RenderingRegistry.registerEntityRenderingHandler(EntityFrog.class, RenderFrog::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityTadpole.class, RenderTadpole::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityAllay.class, RenderAllay::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityWarden.class, RenderWarden::new);
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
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

    @Override
    public void setLastDeath(boolean known, int dimension, BlockPos pos) {
        ClientLastDeathData.set(known, dimension, pos);
    }

    @Override
    public void handleLevelEvent(int type, BlockPos pos, int data) {
        WildParticles.showLevelEvent(type, pos, data);
    }

    @Override
    public void showVibration(BlockPos from, BlockPos to, int entityId, int ticks) {
        WildParticles.showVibration(from, to, entityId, ticks);
    }

    @Override
    public void showParticles(WildParticle type, double[] values, int count) {
        WildParticles.spawn(type, values, count);
    }

    @Override
    public void setGoatHorns(int entityId, boolean left, boolean right) {
        World world = Minecraft.getMinecraft().world;
        Entity goat = world == null ? null : world.getEntityByID(entityId);
        if (goat instanceof EntityAgeable) {
            GoatHorns.set((EntityAgeable) goat, left, right);
        }
    }
}

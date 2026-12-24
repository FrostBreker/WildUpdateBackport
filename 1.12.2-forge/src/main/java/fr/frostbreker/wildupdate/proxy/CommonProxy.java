package fr.frostbreker.wildupdate.proxy;

import fr.frostbreker.wildupdate.util.WildParticle;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

public class CommonProxy {
    public void preInit(FMLPreInitializationEvent event) {
    }

    public void init(FMLInitializationEvent event) {
    }

    public void postInit(FMLPostInitializationEvent event) {
    }

    // What the packets of the server show on a client.

    public void setLastDeath(boolean known, int dimension, BlockPos pos) {
    }

    public void handleLevelEvent(int type, BlockPos pos, int data) {
    }

    public void showVibration(BlockPos from, BlockPos to, int entityId, int ticks) {
    }

    public void showParticles(WildParticle type, double[] values, int count) {
    }

    public void setGoatHorns(int entityId, boolean left, boolean right) {
    }
}

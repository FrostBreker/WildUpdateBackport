package fr.frostbreker.wildupdate.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.WildChestBoatEntity;
import fr.frostbreker.wildupdate.init.ModEnchantments;
import fr.frostbreker.wildupdate.network.OpenChestBoatInventoryPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.Input;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.ScreenOpenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WildClientEvents {
    private WildClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            DarknessClientHandler.tickClient();
        }
    }

    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Player player = event.getPlayer();
        if (player == null || (!player.isCrouching() && !player.isVisuallyCrawling())) {
            return;
        }
        int level = EnchantmentHelper.getItemEnchantmentLevel(
                ModEnchantments.SWIFT_SNEAK.get(),
                player.getItemBySlot(EquipmentSlot.LEGS)
        );
        if (level <= 0) {
            return;
        }
        float speedFactor = Mth.clamp(0.3F + level * 0.15F, 0.0F, 1.0F);
        float multiplier = speedFactor / 0.3F;
        Input input = event.getInput();
        input.leftImpulse *= multiplier;
        input.forwardImpulse *= multiplier;
    }

    @SubscribeEvent
    public static void onScreenOpen(ScreenOpenEvent event) {
        if (event.getScreen() instanceof InventoryScreen) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getVehicle() instanceof WildChestBoatEntity) {
                event.setCanceled(true);
                WildNetwork.sendToServer(new OpenChestBoatInventoryPacket());
            }
        }
    }

    @SubscribeEvent
    public static void onRenderFog(EntityViewRenderEvent.RenderFogEvent event) {
        if (!DarknessClientHandler.isDarknessActive()) {
            return;
        }
        float factor = DarknessClientHandler.getFactor((float) event.getPartialTicks());
        if (factor <= 0.0F) {
            return;
        }
        float renderDistance = event.getFarPlaneDistance();
        float end = Mth.lerp(factor, renderDistance, 15.0F);
        float start = event.getMode() == FogRenderer.FogMode.FOG_SKY ? 0.0F : end * 0.75F;
        RenderSystem.setShaderFogStart(start);
        RenderSystem.setShaderFogEnd(end);
        event.setNearPlaneDistance(start);
        event.setFarPlaneDistance(end);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFogColors(EntityViewRenderEvent.FogColors event) {
        if (!DarknessClientHandler.isDarknessActive()) {
            return;
        }
        float factor = DarknessClientHandler.getFactor((float) event.getPartialTicks());
        if (factor <= 0.0F) {
            return;
        }
        float keep = 1.0F - factor;
        event.setRed(event.getRed() * keep);
        event.setGreen(event.getGreen() * keep);
        event.setBlue(event.getBlue() * keep);
    }
}

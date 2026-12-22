package fr.frostbreker.wildupdate.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.WildChestBoatEntity;
import fr.frostbreker.wildupdate.init.ModEnchantments;
import fr.frostbreker.wildupdate.network.OpenChestBoatInventoryPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.util.MovementInput;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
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
    public static void onInputUpdate(InputUpdateEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player == null || (!player.isCrouching() && !player.isVisuallyCrawling())) {
            return;
        }
        int level = EnchantmentHelper.getItemEnchantmentLevel(
                ModEnchantments.SWIFT_SNEAK.get(),
                player.getItemBySlot(EquipmentSlotType.LEGS)
        );
        if (level <= 0) return;
        float speedFactor = MathHelper.clamp(0.3F + level * 0.15F, 0.0F, 1.0F);
        float multiplier = speedFactor / 0.3F;
        MovementInput input = event.getMovementInput();
        input.leftImpulse *= multiplier;
        input.forwardImpulse *= multiplier;
    }

    @SubscribeEvent
    public static void onGuiOpen(GuiOpenEvent event) {
        if (event.getGui() instanceof InventoryScreen) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getVehicle() instanceof WildChestBoatEntity) {
                event.setCanceled(true);
                WildNetwork.sendToServer(new OpenChestBoatInventoryPacket());
            }
        }
    }

    @SubscribeEvent
    public static void onRenderFog(EntityViewRenderEvent.RenderFogEvent event) {
        if (!DarknessClientHandler.isDarknessActive()) return;
        float factor = DarknessClientHandler.getFactor((float) event.getRenderPartialTicks());
        if (factor <= 0.0F) return;
        float renderDistance = event.getFarPlaneDistance();
        float end = MathHelper.lerp(factor, renderDistance, 15.0F);
        float start = event.getType() == FogRenderer.FogType.FOG_SKY ? 0.0F : end * 0.75F;
        RenderSystem.fogStart(start);
        RenderSystem.fogEnd(end);
    }

    @SubscribeEvent
    public static void onFogColors(EntityViewRenderEvent.FogColors event) {
        if (!DarknessClientHandler.isDarknessActive()) return;
        float factor = DarknessClientHandler.getFactor((float) event.getRenderPartialTicks());
        if (factor <= 0.0F) return;
        float keep = 1.0F - factor;
        event.setRed(event.getRed() * keep);
        event.setGreen(event.getGreen() * keep);
        event.setBlue(event.getBlue() * keep);
    }
}

package fr.frostbreker.wildupdate.client;

import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraft.client.gui.inventory.GuiInventory;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.entity.EntityWildChestBoat;
import fr.frostbreker.wildupdate.enchantment.EnchantmentSwiftSneak;
import fr.frostbreker.wildupdate.entity.GoatHorns;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class WildClientEvents {
    private static Field leftHorn;
    private static Field rightHorn;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !Minecraft.getMinecraft().isGamePaused()) {
            Darkness.tick();
        }
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (event.getGui() instanceof GuiInventory && player != null && player.getRidingEntity() instanceof EntityWildChestBoat) {
            event.setCanceled(true);
            WildNetwork.CHANNEL.sendToServer(new WildNetwork.PacketOpenChestBoat());
        }
    }

    @SubscribeEvent
    public void onTextures(TextureStitchEvent.Pre event) {
        if (event.getMap() == Minecraft.getMinecraft().getTextureMapBlocks()) {
            WildParticles.registerSprites(event.getMap());
        }
    }

    /** The game has just made the light map of this frame. */
    @SubscribeEvent
    public void onCameraSetup(EntityViewRenderEvent.CameraSetup event) {
        Darkness.darkenLightmap((float) event.getRenderPartialTicks());
    }

    /** Hides the horns that a goat has lost. */
    @SubscribeEvent
    public void onRenderGoat(RenderLivingEvent.Pre<?> event) {
        if (!GoatHorns.isGoat(event.getEntity())) {
            return;
        }
        ModelBase model = event.getRenderer().getMainModel();
        try {
            if (leftHorn == null) {
                Field right = model.getClass().getDeclaredField("rightHorn");
                right.setAccessible(true);
                rightHorn = right;
                Field left = model.getClass().getDeclaredField("leftHorn");
                left.setAccessible(true);
                leftHorn = left;
            }
            ((ModelRenderer) leftHorn.get(model)).isHidden = !GoatHorns.hasLeft((EntityAgeable) event.getEntity());
            ((ModelRenderer) rightHorn.get(model)).isHidden = !GoatHorns.hasRight((EntityAgeable) event.getEntity());
        } catch (ReflectiveOperationException ignored) {
            // A version of Caves and Cliffs Backport whose goats have their horns in the head: they keep them.
        }
    }

    @SubscribeEvent
    public void onInputUpdate(InputUpdateEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player != null && event.getMovementInput().sneak) {
            int level = EnchantmentHelper.getEnchantmentLevel(
                    EnchantmentSwiftSneak.SWIFT_SNEAK,
                    player.getItemStackFromSlot(EntityEquipmentSlot.LEGS)
            );
            if (level > 0) {
                float factor = MathHelper.clamp(0.3F + level * 0.15F, 0.3F, 1.0F) / 0.3F;
                event.getMovementInput().moveForward *= factor;
                event.getMovementInput().moveStrafe *= factor;
            }
        }
    }

    @SubscribeEvent
    public void onFogColors(EntityViewRenderEvent.FogColors event) {
        float strength = Darkness.getFactor((float) event.getRenderPartialTicks());
        if (strength > 0.01F) {
            float keep = 1.0F - strength;
            event.setRed(event.getRed() * keep);
            event.setGreen(event.getGreen() * keep);
            event.setBlue(event.getBlue() * keep);
        }
    }

    @SubscribeEvent
    public void onFogDensity(EntityViewRenderEvent.FogDensity event) {
        float strength = Darkness.getFactor((float) event.getRenderPartialTicks());
        if (strength > 0.01F) {
            float far = Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16.0F;
            float end = far + (15.0F - far) * strength;
            GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
            GlStateManager.setFogStart(end * 0.75F);
            GlStateManager.setFogEnd(end);
            event.setDensity(0.15F * strength);
            event.setCanceled(true);
        }
    }
}

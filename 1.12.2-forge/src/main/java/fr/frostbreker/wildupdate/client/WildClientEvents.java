package fr.frostbreker.wildupdate.client;

import fr.frostbreker.wildupdate.effect.PotionDarkness;
import fr.frostbreker.wildupdate.enchantment.EnchantmentSwiftSneak;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class WildClientEvents {
    private static float darknessFactor = 0.0F;
    private static float prevDarknessFactor = 0.0F;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        prevDarknessFactor = darknessFactor;
        if (player != null && player.isPotionActive(PotionDarkness.DARKNESS)) {
            PotionEffect effect = player.getActivePotionEffect(PotionDarkness.DARKNESS);
            float target = (effect != null && effect.getDuration() > 22) ? 1.0F : 0.0F;
            darknessFactor += (target - darknessFactor) * 0.09F;
        } else {
            darknessFactor *= 0.85F;
            if (darknessFactor < 0.005F) darknessFactor = 0.0F;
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
        float strength = getDarknessStrength((float) event.getRenderPartialTicks());
        if (strength > 0.01F) {
            float keep = 1.0F - strength;
            event.setRed(event.getRed() * keep);
            event.setGreen(event.getGreen() * keep);
            event.setBlue(event.getBlue() * keep);
        }
    }

    @SubscribeEvent
    public void onFogDensity(EntityViewRenderEvent.FogDensity event) {
        float strength = getDarknessStrength((float) event.getRenderPartialTicks());
        if (strength > 0.01F) {
            float pulse = 0.5F + 0.5F * MathHelper.cos((float) (System.currentTimeMillis() % 4000L) / 4000.0F * (float) Math.PI * 2.0F);
            float dist = 64.0F + ((15.0F - pulse * 5.0F) - 64.0F) * strength;
            GlStateManager.setFog(GlStateManager.FogMode.LINEAR);
            GlStateManager.setFogStart(dist * 0.25F);
            GlStateManager.setFogEnd(dist);
            event.setDensity(0.15F * strength);
            event.setCanceled(true);
        }
    }

    private static float getDarknessStrength(float partialTick) {
        return prevDarknessFactor + (darknessFactor - prevDarknessFactor) * partialTick;
    }
}

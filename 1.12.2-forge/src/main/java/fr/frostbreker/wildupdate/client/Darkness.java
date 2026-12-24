package fr.frostbreker.wildupdate.client;

import fr.frostbreker.wildupdate.effect.PotionDarkness;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/** How strong the Darkness effect is: it comes and goes within 22 ticks, and pulses in between. */
final class Darkness {
    private static final int FADE_TICKS = 22;

    private static float factor;
    private static float lastFactor;
    private static float start;
    private static float target;
    private static int changedAt;
    private static boolean active;
    /** The light of the game, and the one that this class made out of it. */
    private static final int[] LIGHT = new int[256];
    private static final int[] DARKENED = new int[256];

    private Darkness() {
    }

    static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        PotionEffect effect = mc.player == null ? null : mc.player.getActivePotionEffect(PotionDarkness.DARKNESS);
        lastFactor = factor;
        if (effect == null) {
            factor = lastFactor = start = target = 0.0F;
            active = false;
            return;
        }
        float newTarget = effect.getDuration() > FADE_TICKS ? 1.0F : 0.0F;
        if (!active || newTarget != target) {
            active = true;
            start = factor;
            target = newTarget;
            changedAt = effect.getDuration();
        }
        float progress = MathHelper.clamp((float) (changedAt - effect.getDuration()) / FADE_TICKS, 0.0F, 1.0F);
        factor = start + (target - start) * progress;
    }

    static float getFactor(float partialTicks) {
        return lastFactor + (factor - lastFactor) * partialTicks;
    }

    /** Takes light out of the light map that the game made for this frame. */
    static void darkenLightmap(float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        float strength = getFactor(partialTicks);
        if (mc.player == null) {
            return;
        }
        DynamicTexture texture = ObfuscationReflectionHelper.getPrivateValue(EntityRenderer.class, mc.entityRenderer, "field_78513_d");
        int[] colors = texture.getTextureData();
        // The game makes a new light map once in a tick only.
        boolean ours = Arrays.equals(colors, DARKENED);
        if (strength <= 0.0F) {
            if (ours) {
                System.arraycopy(LIGHT, 0, colors, 0, colors.length);
                texture.updateDynamicTexture();
                Arrays.fill(DARKENED, 0);
            }
            return;
        }
        if (!ours) {
            System.arraycopy(colors, 0, LIGHT, 0, colors.length);
        }
        float pulse = Math.max(0.0F, MathHelper.cos((mc.player.ticksExisted - partialTicks) * (float) Math.PI * 0.025F) * 0.45F * strength);
        int dark = (int) (Math.max(pulse, strength * 0.25F) * 255.0F);
        for (int i = 0; i < colors.length; i++) {
            int color = LIGHT[i];
            colors[i] = color & 0xFF000000 | Math.max(0, (color >> 16 & 255) - dark) << 16
                    | Math.max(0, (color >> 8 & 255) - dark) << 8 | Math.max(0, (color & 255) - dark);
        }
        System.arraycopy(colors, 0, DARKENED, 0, colors.length);
        texture.updateDynamicTexture();
    }
}

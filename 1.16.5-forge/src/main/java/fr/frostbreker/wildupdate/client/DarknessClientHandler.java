package fr.frostbreker.wildupdate.client;

import fr.frostbreker.wildupdate.config.WildClientConfig;
import fr.frostbreker.wildupdate.init.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.potion.EffectInstance;
import net.minecraft.util.math.MathHelper;

public final class DarknessClientHandler {
    private static final int PADDING_TICKS = 22;

    private static float factorCurrent = 0.0F;
    private static float factorPrevious = 0.0F;
    private static float factorStart = 0.0F;
    private static float factorTarget = 0.0F;
    private static int ticksChanged = 0;
    private static boolean hadEffect = false;

    private DarknessClientHandler() {
    }

    public static void tickClient() {
        Minecraft mc = Minecraft.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) {
            reset();
            return;
        }
        EffectInstance effect = player.getEffect(ModEffects.DARKNESS.get());
        factorPrevious = factorCurrent;
        if (effect == null) {
            if (hadEffect) reset();
            return;
        }
        int duration = effect.getDuration();
        float newTarget = duration > PADDING_TICKS ? 1.0F : 0.0F;
        if (!hadEffect || newTarget != factorTarget) {
            hadEffect = true;
            factorStart = factorCurrent;
            factorTarget = newTarget;
            ticksChanged = duration;
        }
        float progress = MathHelper.clamp((float) (ticksChanged - duration) / (float) PADDING_TICKS, 0.0F, 1.0F);
        factorCurrent = MathHelper.lerp(progress, factorStart, factorTarget);
    }

    private static void reset() {
        factorCurrent = 0.0F;
        factorPrevious = 0.0F;
        factorStart = 0.0F;
        factorTarget = 0.0F;
        ticksChanged = 0;
        hadEffect = false;
    }

    public static boolean isDarknessActive() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.hasEffect(ModEffects.DARKNESS.get()) && (factorCurrent > 0.0F || factorPrevious > 0.0F);
    }

    public static float getFactor(float partialTick) {
        return MathHelper.lerp(partialTick, factorPrevious, factorCurrent);
    }

    public static float getDarknessScaleConfig() {
        try {
            return WildClientConfig.DARKNESS_EFFECT_SCALE.get().floatValue();
        } catch (IllegalStateException ignored) {
            return 1.0F;
        }
    }

    public static float getDarknessGamma(float partialTick) {
        return isDarknessActive() ? getFactor(partialTick) * getDarknessScaleConfig() : 0.0F;
    }

    public static float getDarknessPulse(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !isDarknessActive()) return 0.0F;
        float scale = getDarknessScaleConfig();
        float f3 = getFactor(partialTick) * scale;
        return Math.max(0.0F, MathHelper.cos(((float) mc.player.tickCount - partialTick) * (float) Math.PI * 0.025F) * 0.45F * f3) * scale;
    }
}

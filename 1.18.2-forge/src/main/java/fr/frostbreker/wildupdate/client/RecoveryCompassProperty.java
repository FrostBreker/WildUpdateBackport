package fr.frostbreker.wildupdate.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Computes the 0..1 needle angle for the Recovery Compass, matching vanilla 1.19 CompassItemPropertyFunction.
 */
public class RecoveryCompassProperty implements ClampedItemPropertyFunction {
    private final CompassWobble wobble = new CompassWobble();
    private final CompassWobble wobbleRandom = new CompassWobble();

    @Override
    public float unclampedCall(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
        Entity holder = entity != null ? entity : stack.getEntityRepresentation();
        if (holder == null) {
            return 0.0F;
        }
        if (level == null && holder.level instanceof ClientLevel clientLevel) {
            level = clientLevel;
        }
        if (level == null) {
            return 0.0F;
        }

        long gameTime = level.getGameTime();
        GlobalPos target = (holder instanceof Player)
                ? ClientLastDeathData.getLastDeathLocation().orElse(null)
                : null;

        if (isValidTarget(holder, level, target)) {
            boolean isLocalPlayer = entity instanceof Player player && player.isLocalPlayer();
            double holderAngle = isLocalPlayer
                    ? holder.getYRot()
                    : getNonPlayerRotation(holder);
            double angle = Mth.positiveModulo(holderAngle / 360.0D, 1.0D);
            double targetAngle = getAngleTo(Vec3.atCenterOf(target.pos()), holder) / ((float) Math.PI * 2F);
            double finalAngle;
            if (isLocalPlayer) {
                if (this.wobble.shouldUpdate(gameTime)) {
                    this.wobble.update(gameTime, 0.5D - (angle - 0.25D));
                }
                finalAngle = targetAngle + this.wobble.rotation;
            } else {
                finalAngle = 0.5D - (angle - 0.25D - targetAngle);
            }
            return Mth.positiveModulo((float) finalAngle, 1.0F);
        } else {
            if (this.wobbleRandom.shouldUpdate(gameTime)) {
                this.wobbleRandom.update(gameTime, Math.random());
            }
            double randAngle = this.wobbleRandom.rotation + (double) (hash(seed) / 2.1474836E9F);
            return Mth.positiveModulo((float) randAngle, 1.0F);
        }
    }

    private static boolean isValidTarget(Entity holder, ClientLevel level, @Nullable GlobalPos target) {
        return target != null
                && target.dimension().equals(level.dimension())
                && target.pos().distToCenterSqr(holder.position()) >= 1.0E-5D;
    }

    private static double getAngleTo(Vec3 target, Entity holder) {
        return Math.atan2(target.z() - holder.getZ(), target.x() - holder.getX());
    }

    private static double getNonPlayerRotation(Entity holder) {
        if (holder instanceof ItemFrame frame) {
            return Mth.wrapDegrees(180 + frame.getDirection().get2DDataValue() * 90 + frame.getRotation() * 45);
        }
        return Mth.wrapDegrees(holder.getYRot());
    }

    private static int hash(int seed) {
        return seed * 1327217883;
    }

    private static class CompassWobble {
        double rotation;
        private double deltaRotation;
        private long lastUpdateTick;

        boolean shouldUpdate(long gameTime) {
            return this.lastUpdateTick != gameTime;
        }

        void update(long gameTime, double target) {
            this.lastUpdateTick = gameTime;
            double diff = target - this.rotation;
            diff = Mth.positiveModulo(diff + 0.5D, 1.0D) - 0.5D;
            this.deltaRotation += diff * 0.1D;
            this.deltaRotation *= 0.8D;
            this.rotation = Mth.positiveModulo(this.rotation + this.deltaRotation, 1.0D);
        }
    }
}

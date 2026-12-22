package fr.frostbreker.wildupdate.client;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;

import javax.annotation.Nullable;

public class RecoveryCompassProperty implements IItemPropertyGetter {
    private double rotation;
    private double deltaRotation;
    private long lastUpdateTick;

    @Override
    public float call(ItemStack stack, @Nullable ClientWorld world, @Nullable LivingEntity entity) {
        Entity holder = entity != null ? entity : stack.getEntityRepresentation();
        if (holder == null) return 0.0F;
        if (world == null && holder.level instanceof ClientWorld) {
            world = (ClientWorld) holder.level;
        }
        if (world == null) return 0.0F;

        GlobalPos target = (holder instanceof PlayerEntity)
                ? ClientLastDeathData.getLastDeathLocation().orElse(null)
                : null;

        double angle;
        if (target != null && target.dimension().equals(world.dimension())
                && target.pos().distSqr(holder.getX(), holder.getY(), holder.getZ(), true) >= 1.0E-5D) {
            Vector3d center = Vector3d.atCenterOf(target.pos());
            double targetAngle = Math.atan2(center.z - holder.getZ(), center.x - holder.getX()) / (Math.PI * 2.0D);
            double holderAngle = MathHelper.positiveModulo(holder.yRot / 360.0D, 1.0D);
            angle = 0.5D - (holderAngle - 0.25D - targetAngle);
        } else {
            angle = Math.random();
        }

        long gameTime = world.getGameTime();
        if (this.lastUpdateTick != gameTime) {
            this.lastUpdateTick = gameTime;
            double diff = MathHelper.positiveModulo(angle - this.rotation + 0.5D, 1.0D) - 0.5D;
            this.deltaRotation += diff * 0.1D;
            this.deltaRotation *= 0.8D;
            this.rotation = MathHelper.positiveModulo(this.rotation + this.deltaRotation, 1.0D);
        }
        return MathHelper.positiveModulo((float) this.rotation, 1.0F);
    }
}

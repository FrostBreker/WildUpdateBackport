package fr.frostbreker.wildupdate.entity.frog;

import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.controller.MovementController;
import net.minecraft.util.math.MathHelper;

/** Turns gently, swims up and down with the body, and walks at another pace than it swims. */
class SmoothSwimmingMoveController extends MovementController {
    private final int maxTurnX;
    private final int maxTurnY;
    private final float inWaterSpeed;
    private final float outsideWaterSpeed;
    private final boolean floats;

    SmoothSwimmingMoveController(MobEntity mob, int maxTurnX, int maxTurnY, float inWaterSpeed, float outsideWaterSpeed, boolean floats) {
        super(mob);
        this.maxTurnX = maxTurnX;
        this.maxTurnY = maxTurnY;
        this.inWaterSpeed = inWaterSpeed;
        this.outsideWaterSpeed = outsideWaterSpeed;
        this.floats = floats;
    }

    @Override
    public void tick() {
        if (this.floats && this.mob.isInWater()) {
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().add(0.0D, 0.005D, 0.0D));
        }
        if (this.operation != Action.MOVE_TO || this.mob.getNavigation().isDone()) {
            this.mob.setSpeed(0.0F);
            this.mob.setXxa(0.0F);
            this.mob.setYya(0.0F);
            this.mob.setZza(0.0F);
            return;
        }
        double dx = this.wantedX - this.mob.getX();
        double dy = this.wantedY - this.mob.getY();
        double dz = this.wantedZ - this.mob.getZ();
        if (dx * dx + dy * dy + dz * dz < 2.5E-7D) {
            this.mob.setZza(0.0F);
            return;
        }
        float heading = (float) Math.toDegrees(MathHelper.atan2(dz, dx)) - 90.0F;
        this.mob.yRot = this.rotlerp(this.mob.yRot, heading, this.maxTurnY);
        this.mob.yBodyRot = this.mob.yRot;
        this.mob.yHeadRot = this.mob.yRot;
        float speed = (float) (this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED));
        if (!this.mob.isInWater()) {
            this.mob.setSpeed(speed * this.outsideWaterSpeed);
            return;
        }
        this.mob.setSpeed(speed * this.inWaterSpeed);
        double horizontal = MathHelper.sqrt(dx * dx + dz * dz);
        if (Math.abs(dy) > 1.0E-5D || horizontal > 1.0E-5D) {
            float slope = -(float) Math.toDegrees(MathHelper.atan2(dy, horizontal));
            slope = MathHelper.clamp(MathHelper.wrapDegrees(slope), -this.maxTurnX, this.maxTurnX);
            this.mob.xRot = this.rotlerp(this.mob.xRot, slope, 5.0F);
        }
        float pitch = this.mob.xRot * (float) (Math.PI / 180.0D);
        this.mob.zza = MathHelper.cos(pitch) * speed;
        this.mob.yya = -MathHelper.sin(pitch) * speed;
    }
}

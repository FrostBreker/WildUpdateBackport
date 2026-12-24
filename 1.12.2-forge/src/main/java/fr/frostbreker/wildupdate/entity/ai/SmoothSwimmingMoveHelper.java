package fr.frostbreker.wildupdate.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.math.MathHelper;

/** Turns gently, swims up and down with the body, and walks at another pace than it swims. */
public class SmoothSwimmingMoveHelper extends EntityMoveHelper {
    private static final int MAX_TURN_X = 85;
    private static final int MAX_TURN_Y = 10;
    private static final float WATER_SPEED = 0.02F;
    private static final float LAND_SPEED = 0.1F;

    public SmoothSwimmingMoveHelper(EntityLiving mob) {
        super(mob);
    }

    @Override
    public void onUpdateMoveHelper() {
        if (this.entity.isInWater()) {
            this.entity.motionY += 0.005D;
        }
        if (this.action != Action.MOVE_TO || this.entity.getNavigator().noPath()) {
            this.stop();
            return;
        }
        double dx = this.posX - this.entity.posX;
        double dy = this.posY - this.entity.posY;
        double dz = this.posZ - this.entity.posZ;
        if (dx * dx + dy * dy + dz * dz < 2.5E-7D) {
            this.entity.setMoveForward(0.0F);
            return;
        }
        float heading = (float) Math.toDegrees(MathHelper.atan2(dz, dx)) - 90.0F;
        this.entity.rotationYaw = this.limitAngle(this.entity.rotationYaw, heading, MAX_TURN_Y);
        this.entity.renderYawOffset = this.entity.rotationYaw;
        this.entity.rotationYawHead = this.entity.rotationYaw;
        float speed = (float) (this.speed * this.entity.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue());
        if (!this.entity.isInWater()) {
            this.entity.setAIMoveSpeed(speed * LAND_SPEED);
            // Only what the step height does not climb needs a jump.
            if (dy > this.entity.stepHeight && dx * dx + dz * dz < 1.0D) {
                this.entity.getJumpHelper().setJumping();
            }
            return;
        }
        this.entity.setAIMoveSpeed(speed * WATER_SPEED);
        double horizontal = MathHelper.sqrt(dx * dx + dz * dz);
        if (Math.abs(dy) > 1.0E-5D || horizontal > 1.0E-5D) {
            float slope = -(float) Math.toDegrees(MathHelper.atan2(dy, horizontal));
            slope = MathHelper.clamp(MathHelper.wrapDegrees(slope), -MAX_TURN_X, MAX_TURN_X);
            this.entity.rotationPitch = this.limitAngle(this.entity.rotationPitch, slope, 5.0F);
        }
        float pitch = this.entity.rotationPitch * (float) (Math.PI / 180.0D);
        this.entity.setMoveForward(MathHelper.cos(pitch) * speed);
        this.entity.setMoveVertical(-MathHelper.sin(pitch) * speed);
    }

    private void stop() {
        this.entity.setAIMoveSpeed(0.0F);
        this.entity.setMoveStrafing(0.0F);
        this.entity.setMoveVertical(0.0F);
        this.entity.setMoveForward(0.0F);
    }
}

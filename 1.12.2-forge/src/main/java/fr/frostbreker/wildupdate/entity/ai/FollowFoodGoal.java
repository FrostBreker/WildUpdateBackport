package fr.frostbreker.wildupdate.entity.ai;

import javax.annotation.Nullable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;

/** Follows a player who holds the food. The vanilla goal only accepts mobs that walk. */
public final class FollowFoodGoal extends EntityAIBase {
    private static final double RANGE = 10.0D;
    private static final double STOP_DISTANCE_SQR = 6.25D;
    private static final int COOLDOWN = 34;

    private final EntityCreature mob;
    private final double speed;
    private final Item food;
    @Nullable
    private EntityPlayer player;
    private int cooldown;

    public FollowFoodGoal(EntityCreature mob, double speed, Item food) {
        this.mob = mob;
        this.speed = speed;
        this.food = food;
        this.setMutexBits(3);
    }

    /** The game asks once in three ticks. */
    @Override
    public boolean shouldExecute() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        return this.findPlayer();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.findPlayer();
    }

    private boolean findPlayer() {
        this.player = this.mob.world.getClosestPlayerToEntity(this.mob, RANGE);
        return this.player != null && !this.player.isSpectator()
                && (this.player.getHeldItemMainhand().getItem() == this.food || this.player.getHeldItemOffhand().getItem() == this.food);
    }

    @Override
    public void resetTask() {
        this.player = null;
        this.cooldown = COOLDOWN;
        this.mob.getNavigator().clearPath();
    }

    @Override
    public void updateTask() {
        if (this.player == null) {
            return;
        }
        this.mob.getLookHelper().setLookPositionWithEntity(this.player, this.mob.getHorizontalFaceSpeed() + 20, this.mob.getVerticalFaceSpeed());
        if (this.mob.getDistanceSq(this.player) < STOP_DISTANCE_SQR) {
            this.mob.getNavigator().clearPath();
        } else {
            this.mob.getNavigator().tryMoveToEntityLiving(this.player, this.speed);
        }
    }
}

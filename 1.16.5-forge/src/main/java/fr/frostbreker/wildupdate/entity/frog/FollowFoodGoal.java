package fr.frostbreker.wildupdate.entity.frog;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.entity.CreatureEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.crafting.Ingredient;

/** Follows a player who holds the food. The 1.16.5 TemptGoal refuses the navigations of the frog and the tadpole. */
final class FollowFoodGoal extends Goal {
    private static final double RANGE = 10.0D;
    private static final double STOP_DISTANCE_SQR = 6.25D;
    private static final int COOLDOWN = 100;

    private final CreatureEntity mob;
    private final double speed;
    private final Ingredient food;
    @Nullable
    private PlayerEntity player;
    private int cooldown;

    FollowFoodGoal(CreatureEntity mob, double speed, Ingredient food) {
        this.mob = mob;
        this.speed = speed;
        this.food = food;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        return this.findPlayer();
    }

    @Override
    public boolean canContinueToUse() {
        return this.findPlayer();
    }

    private boolean findPlayer() {
        this.player = this.mob.level.getNearestPlayer(this.mob, RANGE);
        return this.player != null && !this.player.isSpectator()
                && (this.food.test(this.player.getMainHandItem()) || this.food.test(this.player.getOffhandItem()));
    }

    @Override
    public void stop() {
        this.player = null;
        this.cooldown = COOLDOWN;
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.player == null) {
            return;
        }
        this.mob.getLookControl().setLookAt(this.player, this.mob.getMaxHeadYRot() + 20, this.mob.getMaxHeadXRot());
        if (this.mob.distanceToSqr(this.player) < STOP_DISTANCE_SQR) {
            this.mob.getNavigation().stop();
        } else {
            this.mob.getNavigation().moveTo(this.player, this.speed);
        }
    }
}

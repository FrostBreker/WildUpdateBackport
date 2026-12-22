package fr.frostbreker.wildupdate.entity.frog;

import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.PanicGoal;
import net.minecraft.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.passive.fish.AbstractFishEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;

public class TadpoleEntity extends AbstractFishEntity {
    public static final int TICKS_TO_BE_FROG = 24000;
    private int age;

    public TadpoleEntity(EntityType<? extends AbstractFishEntity> type, World level) {
        super(type, level);
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return AbstractFishEntity.createAttributes()
                .add(Attributes.MOVEMENT_SPEED, 1.0D)
                .add(Attributes.MAX_HEALTH, 6.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new PanicGoal(this, 2.0D));
        // 1.16.5 TemptGoal refuses mobs without ground or flying navigation (it throws), so a swimming version.
        this.goalSelector.addGoal(1, new SwimTemptGoal(this, 1.25D, Ingredient.of(Items.SLIME_BALL)));
        this.goalSelector.addGoal(2, new RandomSwimmingGoal(this, 0.5D, 40));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level.isClientSide) {
            this.setAge(this.age + 1);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Age", this.age);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        this.setAge(tag.getInt("Age"));
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TADPOLE_HURT.get();
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TADPOLE_DEATH.get();
    }

    @Override
    protected SoundEvent getFlopSound() {
        return ModSounds.TADPOLE_FLOP.get();
    }

    @Override
    protected ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.TADPOLE_BUCKET.get());
    }

    @Override
    protected void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        CompoundNBT tag = stack.getOrCreateTag();
        tag.putInt("Age", this.getAge());
    }

    @Override
    protected ActionResultType mobInteract(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() == Items.SLIME_BALL) {
            this.feed(player, stack);
            return ActionResultType.sidedSuccess(this.level.isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private void feed(PlayerEntity player, ItemStack stack) {
        if (!player.abilities.instabuild) {
            stack.shrink(1);
        }
        int remaining = Math.max(0, TICKS_TO_BE_FROG - this.age);
        int speedUpSeconds = (int) ((remaining / 20.0F) * 0.1F);
        this.setAge(this.age + speedUpSeconds * 20);
        this.level.addParticle(ParticleTypes.HAPPY_VILLAGER,
                this.getRandomX(1.0D), this.getRandomY() + 0.5D, this.getRandomZ(1.0D),
                0.0D, 0.0D, 0.0D);
    }

    public int getAge() {
        return this.age;
    }

    public void setAge(int newAge) {
        this.age = newAge;
        if (this.age >= TICKS_TO_BE_FROG) {
            this.ageUp();
        }
    }

    private void ageUp() {
        if (this.level instanceof ServerWorld) {
            ServerWorld serverLevel = (ServerWorld) this.level;
            FrogEntity frog = ModEntities.FROG.get().create(serverLevel);
            if (frog != null) {
                frog.moveTo(this.getX(), this.getY(), this.getZ(), this.yRot, this.xRot);
                frog.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(frog.blockPosition()),
                        SpawnReason.CONVERSION, null, null);
                frog.setNoAi(this.isNoAi());
                if (this.hasCustomName()) {
                    frog.setCustomName(this.getCustomName());
                    frog.setCustomNameVisible(this.isCustomNameVisible());
                }
                frog.setPersistenceRequired();
                this.playSound(ModSounds.TADPOLE_GROW_UP.get(), 0.15F, 1.0F);
                serverLevel.addFreshEntityWithPassengers(frog);
                this.remove();
            }
        }
    }

    @Override
    protected boolean shouldDropExperience() {
        return false;
    }

    /** Swims toward a nearby player holding the item, like TemptGoal for 1.19 tadpoles. */
    static final class SwimTemptGoal extends Goal {
        private final TadpoleEntity mob;
        private final double speed;
        private final Ingredient items;
        @Nullable
        private PlayerEntity player;

        SwimTemptGoal(TadpoleEntity mob, double speed, Ingredient items) {
            this.mob = mob;
            this.speed = speed;
            this.items = items;
            this.setFlags(java.util.EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            this.player = this.mob.level.getNearestPlayer(this.mob, 10.0D);
            return this.player != null && !this.player.isSpectator()
                    && (this.items.test(this.player.getMainHandItem()) || this.items.test(this.player.getOffhandItem()));
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void stop() {
            this.player = null;
            this.mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.player == null) {
                return;
            }
            this.mob.getLookControl().setLookAt(this.player, (float) (this.mob.getMaxHeadYRot() + 20), (float) this.mob.getMaxHeadXRot());
            if (this.mob.distanceToSqr(this.player) < 6.25D) {
                this.mob.getNavigation().stop();
            } else {
                this.mob.getNavigation().moveTo(this.player, this.speed);
            }
        }
    }
}

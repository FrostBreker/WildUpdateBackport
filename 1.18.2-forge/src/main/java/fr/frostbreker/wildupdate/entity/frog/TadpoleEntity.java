package fr.frostbreker.wildupdate.entity.frog;

import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class TadpoleEntity extends AbstractFish {
    public static final int TICKS_TO_BE_FROG = 24000;
    private int age;

    public TadpoleEntity(EntityType<? extends AbstractFish> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes()
                .add(Attributes.MOVEMENT_SPEED, 1.0D)
                .add(Attributes.MAX_HEALTH, 6.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new PanicGoal(this, 2.0D));
        this.goalSelector.addGoal(1, new TemptGoal(this, 1.25D, Ingredient.of(Items.SLIME_BALL), false));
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Age", this.age);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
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
    public SoundEvent getPickupSound() {
        return ModSounds.BUCKET_FILL_TADPOLE.get();
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.TADPOLE_BUCKET.get());
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("Age", this.getAge());
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        super.loadFromBucketTag(tag);
        if (tag.contains("Age")) {
            this.setAge(tag.getInt("Age"));
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.SLIME_BALL)) {
            this.feed(player, stack);
            return InteractionResult.sidedSuccess(this.level.isClientSide);
        }
        return Bucketable.bucketMobPickup(player, hand, this).orElse(super.mobInteract(player, hand));
    }

    private void feed(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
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
        if (this.level instanceof ServerLevel serverLevel) {
            FrogEntity frog = ModEntities.FROG.get().create(serverLevel);
            if (frog != null) {
                frog.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
                frog.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(frog.blockPosition()),
                        MobSpawnType.CONVERSION, null, null);
                frog.setNoAi(this.isNoAi());
                if (this.hasCustomName()) {
                    frog.setCustomName(this.getCustomName());
                    frog.setCustomNameVisible(this.isCustomNameVisible());
                }
                frog.setPersistenceRequired();
                this.playSound(ModSounds.TADPOLE_GROW_UP.get(), 0.15F, 1.0F);
                serverLevel.addFreshEntityWithPassengers(frog);
                this.discard();
            }
        }
    }

    @Override
    protected boolean shouldDropExperience() {
        return false;
    }
}

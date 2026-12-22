package fr.frostbreker.wildupdate.entity.frog;

import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.block.BlockState;
import net.minecraft.entity.AgeableEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ILivingEntityData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.BreedGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAtGoal;
import net.minecraft.entity.ai.goal.LookRandomlyGoal;
import net.minecraft.entity.ai.goal.PanicGoal;
import net.minecraft.entity.ai.goal.RandomWalkingGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.monster.SlimeEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.Direction;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.IServerWorld;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;

public class FrogEntity extends AnimalEntity {
    private static final DataParameter<Integer> DATA_VARIANT_ID =
            EntityDataManager.defineId(FrogEntity.class, DataSerializers.INT);
    private static final DataParameter<Byte> DATA_ACTION_STATE =
            EntityDataManager.defineId(FrogEntity.class, DataSerializers.BYTE);

    public static final byte STATE_IDLE = 0;
    public static final byte STATE_CROAKING = 1;
    public static final byte STATE_USING_TONGUE = 2;
    public static final byte STATE_LONG_JUMPING = 3;

    public final AnimationState jumpAnimationState = new AnimationState();
    public final AnimationState croakAnimationState = new AnimationState();
    public final AnimationState tongueAnimationState = new AnimationState();
    public final AnimationState walkAnimationState = new AnimationState();
    public final AnimationState swimAnimationState = new AnimationState();
    public final AnimationState swimIdleAnimationState = new AnimationState();

    private boolean pregnant = false;
    private int croakCooldown = 80;
    private int longJumpCooldown = 100;

    public FrogEntity(EntityType<? extends AnimalEntity> type, World level) {
        super(type, level);
        this.setPathfindingMalus(PathNodeType.WATER, 4.0F);
        this.setPathfindingMalus(PathNodeType.TRAPDOOR, -1.0F);
        this.maxUpStep = 1.0F;
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return AnimalEntity.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D);
    }

    public static boolean checkFrogSpawnRules(EntityType<FrogEntity> type, IWorld level, SpawnReason spawnType, BlockPos pos, Random random) {
        return level.getBlockState(pos.below()).is(ModTags.Blocks.FROGS_SPAWNABLE_ON)
                && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_VARIANT_ID, FrogVariant.TEMPERATE.getId());
        this.entityData.define(DATA_ACTION_STATE, STATE_IDLE);
    }

    public FrogVariant getVariant() {
        return FrogVariant.byId(this.entityData.get(DATA_VARIANT_ID));
    }

    public void setVariant(FrogVariant variant) {
        this.entityData.set(DATA_VARIANT_ID, variant.getId());
    }

    public byte getActionState() {
        return this.entityData.get(DATA_ACTION_STATE);
    }

    public void setActionState(byte state) {
        this.entityData.set(DATA_ACTION_STATE, state);
    }

    public boolean isPregnant() {
        return pregnant;
    }

    public void setPregnant(boolean pregnant) {
        this.pregnant = pregnant;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new PanicGoal(this, 1.8D));
        this.goalSelector.addGoal(1, new FrogLaySpawnGoal(this));
        this.goalSelector.addGoal(2, new FrogTongueAttackGoal(this));
        this.goalSelector.addGoal(3, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new TemptGoal(this, 1.25D, Ingredient.of(Items.SLIME_BALL), false));
        this.goalSelector.addGoal(5, new FrogLongJumpGoal(this));
        this.goalSelector.addGoal(6, new FrogCroakGoal(this));
        this.goalSelector.addGoal(7, new RandomWalkingGoal(this, 1.0D));
        this.goalSelector.addGoal(8, new LookAtGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.addGoal(9, new LookRandomlyGoal(this));
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.getItem() == Items.SLIME_BALL;
    }

    @Override
    public void spawnChildFromBreeding(ServerWorld level, AnimalEntity partner) {
        this.setAge(6000);
        partner.setAge(6000);
        this.resetLove();
        partner.resetLove();
        this.setPregnant(true);
        level.broadcastEntityEvent(this, (byte) 18);
    }

    @Nullable
    @Override
    public AgeableEntity getBreedOffspring(ServerWorld level, AgeableEntity partner) {
        return null;
    }

    @Override
    public ILivingEntityData finalizeSpawn(IServerWorld level, DifficultyInstance difficulty, SpawnReason spawnType, @Nullable ILivingEntityData data, @Nullable CompoundNBT tag) {
        this.setVariant(FrogVariant.fromBiome(level.getBiome(this.blockPosition())));
        return super.finalizeSpawn(level, difficulty, spawnType, data, tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("variant", this.getVariant().getName());
        tag.putBoolean("IsPregnant", this.pregnant);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("variant", 8)) {
            this.setVariant(FrogVariant.byName(tag.getString("variant")));
        }
        this.pregnant = tag.getBoolean("IsPregnant");
    }

    @Override
    public void travel(Vector3d travelVector) {
        if (this.isEffectiveAi() && this.isInWater()) {
            this.moveRelative(this.getSpeed(), travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    protected int calculateFallDamage(float distance, float damageMultiplier) {
        return super.calculateFallDamage(distance, damageMultiplier) - 5;
    }

    @Override
    public void onSyncedDataUpdated(DataParameter<?> key) {
        if (DATA_ACTION_STATE.equals(key)) {
            byte state = this.getActionState();
            if (state == STATE_LONG_JUMPING) {
                this.jumpAnimationState.start(this.tickCount);
            } else {
                this.jumpAnimationState.stop();
            }
            if (state == STATE_CROAKING) {
                this.croakAnimationState.start(this.tickCount);
            } else {
                this.croakAnimationState.stop();
            }
            if (state == STATE_USING_TONGUE) {
                this.tongueAnimationState.start(this.tickCount);
            } else {
                this.tongueAnimationState.stop();
            }
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level.isClientSide) {
            Vector3d delta = this.getDeltaMovement();
            boolean moving = delta.x * delta.x + delta.z * delta.z > 1.0E-6D;
            if (this.isInWaterOrBubble()) {
                this.walkAnimationState.stop();
                if (moving) {
                    this.swimIdleAnimationState.stop();
                    this.swimAnimationState.startIfStopped(this.tickCount);
                } else {
                    this.swimAnimationState.stop();
                    this.swimIdleAnimationState.startIfStopped(this.tickCount);
                }
            } else {
                this.swimAnimationState.stop();
                this.swimIdleAnimationState.stop();
                if (moving && this.onGround && this.getActionState() == STATE_IDLE) {
                    this.walkAnimationState.startIfStopped(this.tickCount);
                } else {
                    this.walkAnimationState.stop();
                }
            }
        } else {
            if (croakCooldown > 0) croakCooldown--;
            if (longJumpCooldown > 0) longJumpCooldown--;
            if (this.getActionState() == STATE_LONG_JUMPING && (this.onGround || this.isInWater())) {
                this.setActionState(STATE_IDLE);
            }
        }
    }

    public static boolean canEat(LivingEntity target) {
        if (target instanceof SlimeEntity && ((SlimeEntity) target).getSize() != 1) {
            return false;
        }
        return target.getType() == EntityType.SLIME || target.getType() == EntityType.MAGMA_CUBE;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.FROG_AMBIENT.get();
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.FROG_HURT.get();
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.FROG_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.FROG_STEP.get(), 0.15F, 1.0F);
    }

    private static class FrogCroakGoal extends Goal {
        private final FrogEntity frog;
        private int ticks;

        FrogCroakGoal(FrogEntity frog) {
            this.frog = frog;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return frog.croakCooldown <= 0 && frog.onGround && !frog.isInWater() && !frog.isInLava()
                    && frog.getActionState() == STATE_IDLE && frog.getRandom().nextInt(60) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 60 && !frog.isInWater() && !frog.isInLava();
        }

        @Override
        public void start() {
            ticks = 0;
            frog.getNavigation().stop();
            frog.setActionState(STATE_CROAKING);
        }

        @Override
        public void tick() {
            ticks++;
        }

        @Override
        public void stop() {
            frog.setActionState(STATE_IDLE);
            frog.croakCooldown = 100 + frog.getRandom().nextInt(100);
        }
    }

    private static class FrogLongJumpGoal extends Goal {
        private final FrogEntity frog;
        private BlockPos targetPos;

        FrogLongJumpGoal(FrogEntity frog) {
            this.frog = frog;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (frog.longJumpCooldown > 0 || !frog.onGround || frog.isInWater() || frog.getActionState() != STATE_IDLE) {
                return false;
            }
            if (frog.getRandom().nextInt(40) != 0) {
                return false;
            }
            BlockPos origin = frog.blockPosition();
            for (int attempt = 0; attempt < 10; attempt++) {
                int dx = frog.getRandom().nextInt(9) - 4;
                int dz = frog.getRandom().nextInt(9) - 4;
                if (dx * dx + dz * dz < 4) continue;
                int dy = frog.getRandom().nextInt(5) - 2;
                BlockPos candidate = origin.offset(dx, dy, dz);
                BlockState below = frog.level.getBlockState(candidate.below());
                if (frog.level.getBlockState(candidate).isAir()
                        && (below.is(ModTags.Blocks.FROG_PREFER_JUMP_TO) || below.getMaterial().isSolid())) {
                    targetPos = candidate;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            if (targetPos != null) {
                Vector3d diff = Vector3d.atBottomCenterOf(targetPos).subtract(frog.position());
                double horiz = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
                if (horiz > 0.01D) {
                    double speed = Math.min(1.5D, 0.35D + horiz * 0.14D);
                    frog.setDeltaMovement(diff.x / horiz * speed * 0.55D, 0.55D + Math.max(0.0D, diff.y * 0.1D), diff.z / horiz * speed * 0.55D);
                    frog.yRot = (float) (Math.atan2(diff.z, diff.x) * (180.0D / Math.PI)) - 90.0F;
                    frog.setActionState(STATE_LONG_JUMPING);
                    frog.playSound(ModSounds.FROG_LONG_JUMP.get(), 1.0F, 1.0F);
                }
            }
            frog.longJumpCooldown = 100 + frog.getRandom().nextInt(41);
        }
    }

    private static class FrogLaySpawnGoal extends Goal {
        private final FrogEntity frog;
        private BlockPos waterTarget;

        FrogLaySpawnGoal(FrogEntity frog) {
            this.frog = frog;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!frog.isPregnant()) {
                return false;
            }
            BlockPos origin = frog.blockPosition();
            for (BlockPos p : BlockPos.withinManhattan(origin, 8, 3, 8)) {
                if (isValidSpawnSpot(p)) {
                    waterTarget = p.immutable();
                    return true;
                }
            }
            return false;
        }

        private boolean isValidSpawnSpot(BlockPos waterPos) {
            return frog.level.getFluidState(waterPos).getType() == Fluids.WATER
                    && frog.level.getBlockState(waterPos.above()).isAir()
                    && !frog.level.getBlockState(waterPos).isFaceSturdy(frog.level, waterPos, Direction.UP);
        }

        @Override
        public boolean canContinueToUse() {
            return frog.isPregnant() && waterTarget != null && isValidSpawnSpot(waterTarget);
        }

        @Override
        public void tick() {
            if (waterTarget == null) return;
            if (frog.blockPosition().distSqr(waterTarget) <= 4.0D) {
                frog.level.setBlock(waterTarget.above(), ModBlocks.FROGSPAWN.get().defaultBlockState(), 3);
                frog.level.playSound(null, frog, ModSounds.FROG_LAY_SPAWN.get(), SoundCategory.BLOCKS, 1.0F, 1.0F);
                frog.setPregnant(false);
                waterTarget = null;
            } else {
                frog.getNavigation().moveTo(waterTarget.getX() + 0.5D, waterTarget.getY() + 1.0D, waterTarget.getZ() + 0.5D, 1.0D);
            }
        }
    }

    private static class FrogTongueAttackGoal extends Goal {
        private final FrogEntity frog;
        private LivingEntity target;
        private int state;
        private int timer;
        private int timeout;

        FrogTongueAttackGoal(FrogEntity frog) {
            this.frog = frog;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (frog.isInLove() || frog.getActionState() != STATE_IDLE) {
                return false;
            }
            List<LivingEntity> candidates = frog.level.getEntitiesOfClass(
                    LivingEntity.class,
                    frog.getBoundingBox().inflate(10.0D),
                    e -> e.isAlive() && FrogEntity.canEat(e) && frog.canSee(e)
            );
            candidates.sort(Comparator.comparingDouble(frog::distanceToSqr));
            if (!candidates.isEmpty()) {
                this.target = candidates.get(0);
                return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && (state == 2 || target.isAlive()) && timeout < 100;
        }

        @Override
        public void start() {
            state = 0;
            timer = 0;
            timeout = 0;
        }

        @Override
        public void tick() {
            timeout++;
            if (target != null && target.isAlive()) {
                frog.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
            if (state == 0) {
                if (target == null || !target.isAlive()) return;
                if (frog.distanceTo(target) < 1.75F) {
                    frog.getNavigation().stop();
                    frog.setActionState(STATE_USING_TONGUE);
                    frog.playSound(ModSounds.FROG_TONGUE.get(), 2.0F, 1.0F);
                    Vector3d pull = frog.position().subtract(target.position()).normalize().scale(0.75D);
                    target.setDeltaMovement(pull);
                    state = 1;
                    timer = 0;
                } else if (timeout % 10 == 1) {
                    frog.getNavigation().moveTo(target, 1.5D);
                }
            } else if (state == 1) {
                timer++;
                if (timer >= 6) {
                    if (target != null && target.isAlive()) {
                        frog.playSound(ModSounds.FROG_EAT.get(), 2.0F, 1.0F);
                        frog.doHurtTarget(target);
                        if (!target.isAlive()) {
                            target.remove();
                        }
                    }
                    state = 2;
                    timer = 0;
                }
            } else {
                timer++;
                if (timer >= 10) {
                    timeout = 100;
                }
            }
        }

        @Override
        public void stop() {
            frog.setActionState(STATE_IDLE);
            target = null;
        }
    }
}

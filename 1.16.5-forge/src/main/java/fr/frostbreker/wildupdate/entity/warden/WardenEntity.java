package fr.frostbreker.wildupdate.entity.warden;

import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.wildupdate.block.SculkShriekerTileEntity;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModParticles;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ILivingEntityData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Pose;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.RandomWalkingGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.particles.BlockParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Direction;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.IServerWorld;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class WardenEntity extends MonsterEntity {
    private static final DataParameter<Integer> CLIENT_ANGER_LEVEL =
            EntityDataManager.defineId(WardenEntity.class, DataSerializers.INT);
    private static final DataParameter<Byte> DATA_WARDEN_STATE =
            EntityDataManager.defineId(WardenEntity.class, DataSerializers.BYTE);

    public static final byte STATE_STANDING = 0;
    public static final byte STATE_EMERGING = 1;
    public static final byte STATE_DIGGING = 2;
    public static final byte STATE_ROARING = 3;
    public static final byte STATE_SNIFFING = 4;

    private static final int MAX_ANGER = 150;
    private static final int DIG_COOLDOWN_TICKS = 1200;
    private static final int EMERGE_DURATION = 134;
    private static final int DIG_DURATION = 100;
    private static final int ROAR_DURATION = 84;
    private static final int SNIFF_DURATION = 84;
    private static final int SONIC_BOOM_DURATION = 60;
    private static final int SONIC_BOOM_FIRE_TICK = 34;

    private static final EntitySize DIGGING_DIMENSIONS = EntitySize.scalable(0.9F, 1.0F);

    public final AnimationState roarAnimationState = new AnimationState();
    public final AnimationState sniffAnimationState = new AnimationState();
    public final AnimationState emergeAnimationState = new AnimationState();
    public final AnimationState diggingAnimationState = new AnimationState();
    public final AnimationState attackAnimationState = new AnimationState();
    public final AnimationState sonicBoomAnimationState = new AnimationState();

    private int tendrilAnimation;
    private int tendrilAnimationO;
    private int heartAnimation;
    private int heartAnimationO;

    private final Map<UUID, Integer> angerMap = new HashMap<>();
    private int digCooldown = DIG_COOLDOWN_TICKS;
    private int stateTicks;
    private int sniffCooldown = 140;
    private int vibrationCooldown;
    private int touchCooldown;
    private int meleeCooldown;
    private int sonicBoomCooldown = 200;
    private int sonicBoomActiveTicks;
    @Nullable
    private BlockPos disturbanceLocation;
    private int disturbanceTimer;
    @Nullable
    private LivingEntity roarTarget;

    public WardenEntity(EntityType<? extends MonsterEntity> type, World level) {
        super(type, level);
        this.xpReward = 5;
        this.getNavigation().setCanFloat(true);
        this.setPathfindingMalus(PathNodeType.UNPASSABLE_RAIL, 0.0F);
        this.setPathfindingMalus(PathNodeType.DAMAGE_OTHER, 8.0F);
        this.setPathfindingMalus(PathNodeType.LAVA, 8.0F);
        this.setPathfindingMalus(PathNodeType.DAMAGE_FIRE, 0.0F);
        this.setPathfindingMalus(PathNodeType.DANGER_FIRE, 0.0F);
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MonsterEntity.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5D)
                .add(Attributes.ATTACK_DAMAGE, 30.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CLIENT_ANGER_LEVEL, 0);
        this.entityData.define(DATA_WARDEN_STATE, STATE_STANDING);
    }

    public byte getWardenState() {
        return this.entityData.get(DATA_WARDEN_STATE);
    }

    public void setWardenState(byte state) {
        this.entityData.set(DATA_WARDEN_STATE, state);
        this.refreshDimensions();
    }

    public int getClientAngerLevel() {
        return this.entityData.get(CLIENT_ANGER_LEVEL);
    }

    public AngerLevel getAngerLevel() {
        return AngerLevel.byAnger(this.getActiveAnger());
    }

    public int getActiveAnger() {
        int max = 0;
        for (int v : this.angerMap.values()) {
            if (v > max) max = v;
        }
        return max;
    }

    @Override
    public EntitySize getDimensions(Pose pose) {
        byte state = this.getWardenState();
        if (state == STATE_EMERGING || state == STATE_DIGGING) {
            return DIGGING_DIMENSIONS;
        }
        return super.getDimensions(pose);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new SwimGoal(this));
        this.goalSelector.addGoal(1, new WardenCombatGoal(this));
        this.goalSelector.addGoal(2, new WardenInvestigateGoal(this));
        this.goalSelector.addGoal(3, new RandomWalkingGoal(this, 0.5D));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        byte state = this.getWardenState();
        if ((state == STATE_DIGGING || state == STATE_EMERGING) && !source.isBypassInvul()) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean ignoreExplosion() {
        byte state = this.getWardenState();
        return state == STATE_DIGGING || state == STATE_EMERGING;
    }

    @Override
    public boolean isPushable() {
        byte state = this.getWardenState();
        return state != STATE_DIGGING && state != STATE_EMERGING && super.isPushable();
    }

    @Override
    protected void doPush(Entity entity) {
        if (!this.isNoAi() && !this.level.isClientSide && this.touchCooldown <= 0 && entity instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) entity;
            if (canTargetEntity(living)) {
                this.increaseAngerAt(living, 35, true);
                this.setDisturbanceLocation(living.blockPosition());
                this.touchCooldown = 20;
            }
        }
        super.doPush(entity);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (!this.level.isClientSide && !this.isNoAi() && hurt) {
            Entity attacker = source.getEntity();
            if (attacker instanceof LivingEntity && canTargetEntity(attacker)) {
                LivingEntity living = (LivingEntity) attacker;
                this.increaseAngerAt(living, AngerLevel.ANGRY.getMinimumAnger() + 20, false);
                if (this.getTarget() == null && (source.getDirectEntity() == attacker || this.distanceTo(attacker) < 5.0F)) {
                    this.setAttackTargetAndCooldown(living);
                }
            }
        }
        return hurt;
    }

    private void setAttackTargetAndCooldown(LivingEntity target) {
        this.setTarget(target);
        this.sonicBoomCooldown = 200;
    }

    public boolean canTargetEntity(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity)) return false;
        LivingEntity living = (LivingEntity) entity;
        if (living.level != this.level || !living.isAlive() || living.isInvulnerable()) return false;
        if (living instanceof ArmorStandEntity || living instanceof WardenEntity) return false;
        if (living instanceof PlayerEntity) {
            PlayerEntity p = (PlayerEntity) living;
            if (p.isCreative() || p.isSpectator()) return false;
        }
        if (this.isAlliedTo(living)) return false;
        return this.level.getWorldBorder().isWithinBounds(living.getBoundingBox());
    }

    public void increaseAngerAt(@Nullable Entity entity, int amount, boolean playListeningSound) {
        if (entity == null || !canTargetEntity(entity)) return;
        int current = this.angerMap.getOrDefault(entity.getUUID(), 0);
        int updated = Math.min(MAX_ANGER, current + amount);
        this.angerMap.put(entity.getUUID(), updated);
        this.digCooldown = DIG_COOLDOWN_TICKS;

        if (playListeningSound) {
            this.playSound(this.getAngerLevel().getListeningSound(), 10.0F, 1.0F);
        }

        if (AngerLevel.byAnger(updated).isAngry() && entity instanceof PlayerEntity && !(this.getTarget() instanceof PlayerEntity)) {
            this.setTarget(null);
        }
    }

    @Nullable
    public LivingEntity getEntityAngryAt() {
        if (!(this.level instanceof ServerWorld)) return null;
        ServerWorld serverLevel = (ServerWorld) this.level;
        LivingEntity best = null;
        int bestAnger = 0;
        for (Map.Entry<UUID, Integer> entry : this.angerMap.entrySet()) {
            Entity e = serverLevel.getEntity(entry.getKey());
            if (e instanceof LivingEntity && canTargetEntity(e)) {
                LivingEntity living = (LivingEntity) e;
                int anger = entry.getValue();
                if (anger > bestAnger || (anger == bestAnger && living instanceof PlayerEntity && !(best instanceof PlayerEntity))) {
                    bestAnger = anger;
                    best = living;
                }
            }
        }
        return best;
    }

    public void setDisturbanceLocation(BlockPos pos) {
        byte state = this.getWardenState();
        if (state == STATE_EMERGING || state == STATE_DIGGING) return;
        this.digCooldown = DIG_COOLDOWN_TICKS;
        this.sniffCooldown = Math.max(this.sniffCooldown, 100);
        this.disturbanceLocation = pos.immutable();
        this.disturbanceTimer = 100;
    }

    public void onVibrationHeard(BlockPos pos, @Nullable Entity source) {
        if (this.level.isClientSide || this.isNoAi() || !this.isAlive() || this.vibrationCooldown > 0) return;
        byte state = this.getWardenState();
        if (state == STATE_EMERGING || state == STATE_DIGGING) return;
        if (source instanceof LivingEntity && !canTargetEntity(source)) return;

        this.vibrationCooldown = 40;
        this.level.broadcastEntityEvent(this, (byte) 61);
        this.playSound(ModSounds.WARDEN_TENDRIL_CLICKS.get(), 5.0F, this.getVoicePitch());

        if (source != null) {
            this.increaseAngerAt(source, 35, true);
        }
        if (!this.getAngerLevel().isAngry()) {
            this.setDisturbanceLocation(pos);
        }
    }

    @Override
    public ILivingEntityData finalizeSpawn(IServerWorld level, DifficultyInstance difficulty, SpawnReason spawnType,
                                           @Nullable ILivingEntityData data, @Nullable CompoundNBT tag) {
        this.digCooldown = DIG_COOLDOWN_TICKS;
        if (spawnType == SpawnReason.TRIGGERED) {
            this.setWardenState(STATE_EMERGING);
            this.stateTicks = EMERGE_DURATION;
            this.playSound(ModSounds.WARDEN_EMERGE.get(), 5.0F, 1.0F);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, data, tag);
    }

    public static boolean trySummonWarden(ServerWorld level, BlockPos shriekerPos) {
        int[] dyOrder = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6};
        for (int attempt = 0; attempt < 24; attempt++) {
            int x = shriekerPos.getX() + level.random.nextInt(11) - 5;
            int z = shriekerPos.getZ() + level.random.nextInt(11) - 5;
            for (int dy : dyOrder) {
                BlockPos pos = new BlockPos(x, shriekerPos.getY() + dy, z);
                BlockState below = level.getBlockState(pos.below());
                BlockState at = level.getBlockState(pos);
                BlockState above = level.getBlockState(pos.above());
                BlockState above2 = level.getBlockState(pos.above(2));
                if (below.isFaceSturdy(level, pos.below(), Direction.UP)
                        && at.getCollisionShape(level, pos).isEmpty()
                        && above.getCollisionShape(level, pos.above()).isEmpty()
                        && above2.getCollisionShape(level, pos.above(2)).isEmpty()
                        && level.getWorldBorder().isWithinBounds(pos)) {
                    WardenEntity warden = ModEntities.WARDEN.get().create(level);
                    if (warden != null) {
                        warden.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
                        warden.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), SpawnReason.TRIGGERED, null, null);
                        if (level.noCollision(warden)) {
                            level.addFreshEntity(warden);
                            warden.setDisturbanceLocation(shriekerPos);
                            PlayerEntity nearest = level.getNearestPlayer(warden, 24.0D);
                            if (nearest != null && warden.canTargetEntity(nearest)) {
                                warden.increaseAngerAt(nearest, 35, false);
                            }
                            warden.playSound(ModSounds.WARDEN_AGITATED.get(), 5.0F, 1.0F);
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level.isClientSide) {
            tickClient();
        } else {
            tickServer();
        }
    }

    private void tickClient() {
        this.tendrilAnimationO = this.tendrilAnimation;
        if (this.tendrilAnimation > 0) this.tendrilAnimation--;

        this.heartAnimationO = this.heartAnimation;
        if (this.heartAnimation > 0) this.heartAnimation--;

        byte state = this.getWardenState();
        if (state == STATE_EMERGING) {
            this.emergeAnimationState.startIfStopped(this.tickCount);
            spawnDiggingParticles();
        } else {
            this.emergeAnimationState.stop();
        }
        if (state == STATE_DIGGING) {
            this.diggingAnimationState.startIfStopped(this.tickCount);
            spawnDiggingParticles();
        } else {
            this.diggingAnimationState.stop();
        }
        if (state == STATE_ROARING) {
            this.roarAnimationState.startIfStopped(this.tickCount);
        } else {
            this.roarAnimationState.stop();
        }
        if (state == STATE_SNIFFING) {
            this.sniffAnimationState.startIfStopped(this.tickCount);
        } else {
            this.sniffAnimationState.stop();
        }

        int heartDelay = 40 - MathHelper.floor(MathHelper.clamp(this.getClientAngerLevel() / 80.0F, 0.0F, 1.0F) * 30.0F);
        if (this.tickCount % Math.max(10, heartDelay) == 0) {
            this.heartAnimation = 10;
            if (!this.isSilent()) {
                this.level.playLocalSound(this.getX(), this.getY(), this.getZ(),
                        ModSounds.WARDEN_HEARTBEAT.get(), this.getSoundSource(), 5.0F, this.getVoicePitch(), false);
            }
        }
    }

    private void spawnDiggingParticles() {
        BlockPos below = this.blockPosition().below();
        BlockState state = this.level.getBlockState(below);
        if (state.getRenderShape() != BlockRenderType.INVISIBLE) {
            for (int i = 0; i < 6; i++) {
                double px = this.getX() + (this.random.nextDouble() - 0.5D) * 0.9D;
                double pz = this.getZ() + (this.random.nextDouble() - 0.5D) * 0.9D;
                this.level.addParticle(new BlockParticleData(ParticleTypes.BLOCK, state), px, this.getY(), pz, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private void tickServer() {
        ServerWorld serverLevel = (ServerWorld) this.level;

        if ((this.tickCount + this.getId()) % 120 == 0 && !this.isNoAi()) {
            SculkShriekerTileEntity.applyDarknessAround(serverLevel, this.position(), this, 20);
        }

        if (this.tickCount % 20 == 0) {
            Iterator<Map.Entry<UUID, Integer>> it = this.angerMap.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> entry = it.next();
                int next = entry.getValue() - 1;
                Entity e = serverLevel.getEntity(entry.getKey());
                if (next <= 0 || (e != null && !canTargetEntity(e))) {
                    it.remove();
                } else {
                    entry.setValue(next);
                }
            }
            this.entityData.set(CLIENT_ANGER_LEVEL, this.getActiveAnger());
        }

        if (this.vibrationCooldown > 0) this.vibrationCooldown--;
        if (this.touchCooldown > 0) this.touchCooldown--;
        if (this.meleeCooldown > 0) this.meleeCooldown--;
        if (this.sonicBoomCooldown > 0) this.sonicBoomCooldown--;
        if (this.disturbanceTimer > 0) {
            this.disturbanceTimer--;
            if (this.disturbanceTimer == 0) this.disturbanceLocation = null;
        }
        if (this.isPersistenceRequired()) {
            this.digCooldown = DIG_COOLDOWN_TICKS;
        }

        if (this.vibrationCooldown <= 0 && !this.isNoAi() && this.tickCount % 10 == 0) {
            List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
                    LivingEntity.class,
                    this.getBoundingBox().inflate(16.0D),
                    e -> {
                        if (!canTargetEntity(e) || e.isSteppingCarefully()) return false;
                        Vector3d d = e.getDeltaMovement();
                        return d.x * d.x + d.z * d.z > 0.0025D;
                    }
            );
            if (!nearby.isEmpty()) {
                LivingEntity mover = nearby.get(0);
                this.onVibrationHeard(mover.blockPosition(), mover);
            }
        }

        byte state = this.getWardenState();
        if (state == STATE_EMERGING) {
            this.getNavigation().stop();
            this.stateTicks--;
            if (this.stateTicks <= 0) {
                this.setWardenState(STATE_STANDING);
            }
            return;
        }
        if (state == STATE_DIGGING) {
            this.getNavigation().stop();
            this.stateTicks--;
            if (this.stateTicks <= 0) {
                this.remove();
            }
            return;
        }
        if (state == STATE_ROARING) {
            this.getNavigation().stop();
            if (this.roarTarget != null) {
                this.getLookControl().setLookAt(this.roarTarget, 30.0F, 30.0F);
            }
            if (this.stateTicks == ROAR_DURATION - 25) {
                this.playSound(ModSounds.WARDEN_ROAR.get(), 3.0F, 1.0F);
            }
            this.stateTicks--;
            if (this.stateTicks <= 0) {
                this.setWardenState(STATE_STANDING);
                if (this.roarTarget != null && canTargetEntity(this.roarTarget)) {
                    this.setAttackTargetAndCooldown(this.roarTarget);
                }
                this.roarTarget = null;
            }
            return;
        }
        if (state == STATE_SNIFFING) {
            this.getNavigation().stop();
            this.stateTicks--;
            if (this.stateTicks <= 0) {
                this.setWardenState(STATE_STANDING);
                List<LivingEntity> smelled = serverLevel.getEntitiesOfClass(
                        LivingEntity.class,
                        this.getBoundingBox().inflate(6.0D, 20.0D, 6.0D),
                        this::canTargetEntity
                );
                if (!smelled.isEmpty()) {
                    LivingEntity closest = smelled.get(0);
                    this.increaseAngerAt(closest, 35, true);
                    if (!this.getAngerLevel().isAngry()) {
                        this.setDisturbanceLocation(closest.blockPosition());
                    }
                }
                this.sniffCooldown = 100 + this.random.nextInt(101);
            }
            return;
        }

        LivingEntity angriest = this.getEntityAngryAt();
        if (this.getTarget() == null && angriest != null && AngerLevel.byAnger(this.angerMap.getOrDefault(angriest.getUUID(), 0)).isAngry()) {
            this.roarTarget = angriest;
            this.increaseAngerAt(angriest, 20, false);
            this.setWardenState(STATE_ROARING);
            this.stateTicks = ROAR_DURATION;
            return;
        }

        LivingEntity target = this.getTarget();
        if (target != null) {
            this.digCooldown = DIG_COOLDOWN_TICKS;
            if (!canTargetEntity(target) || !AngerLevel.byAnger(this.angerMap.getOrDefault(target.getUUID(), 0)).isAngry()) {
                if (!canTargetEntity(target)) {
                    this.angerMap.remove(target.getUUID());
                }
                this.setTarget(null);
            }
        } else {
            if (this.sniffCooldown > 0) {
                this.sniffCooldown--;
            } else if (this.disturbanceLocation == null) {
                this.setWardenState(STATE_SNIFFING);
                this.stateTicks = SNIFF_DURATION;
                this.playSound(ModSounds.WARDEN_SNIFF.get(), 5.0F, 1.0F);
                return;
            }

            if (this.digCooldown > 0) {
                this.digCooldown--;
            } else if (!this.isPersistenceRequired()) {
                this.stopRiding();
                this.setWardenState(STATE_DIGGING);
                this.stateTicks = DIG_DURATION;
                this.playSound(ModSounds.WARDEN_DIG.get(), 5.0F, 1.0F);
            }
        }
    }

    public static DamageSource sonicBoomDamage(WardenEntity warden) {
        return new EntityDamageSource("sonic_boom", warden).bypassArmor().bypassMagic().setMagic();
    }

    public float getTendrilAnimation(float partialTick) {
        return MathHelper.lerp(partialTick, (float) this.tendrilAnimationO, (float) this.tendrilAnimation) / 10.0F;
    }

    public float getHeartAnimation(float partialTick) {
        return MathHelper.lerp(partialTick, (float) this.heartAnimationO, (float) this.heartAnimation) / 10.0F;
    }

    @Override
    public void onSyncedDataUpdated(DataParameter<?> key) {
        if (DATA_WARDEN_STATE.equals(key)) {
            byte state = this.getWardenState();
            this.emergeAnimationState.stop();
            this.diggingAnimationState.stop();
            this.roarAnimationState.stop();
            this.sniffAnimationState.stop();
            switch (state) {
                case STATE_EMERGING: this.emergeAnimationState.start(this.tickCount); break;
                case STATE_DIGGING: this.diggingAnimationState.start(this.tickCount); break;
                case STATE_ROARING: this.roarAnimationState.start(this.tickCount); break;
                case STATE_SNIFFING: this.sniffAnimationState.start(this.tickCount); break;
                default: break;
            }
            this.refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) {
            this.roarAnimationState.stop();
            this.attackAnimationState.start(this.tickCount);
        } else if (id == 61) {
            this.tendrilAnimation = 10;
        } else if (id == 62) {
            this.sonicBoomAnimationState.start(this.tickCount);
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        this.level.broadcastEntityEvent(this, (byte) 4);
        this.playSound(ModSounds.WARDEN_ATTACK_IMPACT.get(), 10.0F, this.getVoicePitch());
        this.sonicBoomCooldown = 40;
        if (target instanceof PlayerEntity && ((PlayerEntity) target).isBlocking()) {
            ((PlayerEntity) target).disableShield(true);
        }
        return super.doHurtTarget(target);
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DigCooldown", this.digCooldown);
        ListNBT suspects = new ListNBT();
        for (Map.Entry<UUID, Integer> entry : this.angerMap.entrySet()) {
            CompoundNBT s = new CompoundNBT();
            s.putUUID("uuid", entry.getKey());
            s.putInt("anger", entry.getValue());
            suspects.add(s);
        }
        tag.put("anger", suspects);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("DigCooldown")) {
            this.digCooldown = tag.getInt("DigCooldown");
        }
        this.angerMap.clear();
        ListNBT suspects = tag.getList("anger", 10);
        for (int i = 0; i < suspects.size(); i++) {
            CompoundNBT s = suspects.getCompound(i);
            if (s.hasUUID("uuid")) {
                this.angerMap.put(s.getUUID("uuid"), s.getInt("anger"));
            }
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        byte state = this.getWardenState();
        if (state == STATE_ROARING || state == STATE_DIGGING || state == STATE_EMERGING) {
            return null;
        }
        return this.getAngerLevel().getAmbientSound();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.WARDEN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.WARDEN_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.WARDEN_STEP.get(), 10.0F, 1.0F);
    }

    private static class WardenCombatGoal extends Goal {
        private final WardenEntity warden;

        WardenCombatGoal(WardenEntity warden) {
            this.warden = warden;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return warden.getWardenState() == STATE_STANDING && warden.getTarget() != null && warden.getTarget().isAlive();
        }

        @Override
        public void tick() {
            LivingEntity target = warden.getTarget();
            if (target == null) return;
            warden.getLookControl().setLookAt(target, 30.0F, 30.0F);

            if (warden.sonicBoomActiveTicks > 0) {
                warden.getNavigation().stop();
                warden.sonicBoomActiveTicks--;
                if (warden.sonicBoomActiveTicks == SONIC_BOOM_DURATION - SONIC_BOOM_FIRE_TICK) {
                    fireSonicBoom(target);
                }
                if (warden.sonicBoomActiveTicks == 0) {
                    warden.sonicBoomCooldown = 40;
                }
                return;
            }

            double distSq = warden.distanceToSqr(target);
            double reachDist = warden.getBbWidth() * 2.5F + target.getBbWidth();
            double reach = reachDist * reachDist;

            if (distSq <= reach && warden.meleeCooldown <= 0) {
                warden.doHurtTarget(target);
                warden.meleeCooldown = 18;
            } else {
                warden.getNavigation().moveTo(target, 1.2D);
                double dx = target.getX() - warden.getX();
                double dz = target.getZ() - warden.getZ();
                double dy = Math.abs(target.getY() - warden.getY());
                if (warden.sonicBoomCooldown <= 0 && (dx * dx + dz * dz) <= 225.0D && dy <= 20.0D) {
                    warden.sonicBoomActiveTicks = SONIC_BOOM_DURATION;
                    warden.meleeCooldown = SONIC_BOOM_DURATION;
                    warden.level.broadcastEntityEvent(warden, (byte) 62);
                    warden.playSound(ModSounds.WARDEN_SONIC_CHARGE.get(), 3.0F, 1.0F);
                }
            }
        }

        private void fireSonicBoom(LivingEntity target) {
            if (!(warden.level instanceof ServerWorld)) return;
            ServerWorld serverLevel = (ServerWorld) warden.level;
            Vector3d origin = warden.position().add(0.0D, 1.6D, 0.0D);
            Vector3d targetEye = new Vector3d(target.getX(), target.getEyeY(), target.getZ());
            Vector3d diff = targetEye.subtract(origin);
            Vector3d dir = diff.normalize();
            int steps = MathHelper.floor(diff.length()) + 7;
            for (int i = 1; i < steps; i++) {
                Vector3d p = origin.add(dir.scale(i));
                serverLevel.sendParticles(ModParticles.SONIC_BOOM.get(), p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
            warden.playSound(ModSounds.WARDEN_SONIC_BOOM.get(), 3.0F, 1.0F);
            target.hurt(sonicBoomDamage(warden), 10.0F);
            double kr = 1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            target.push(dir.x * 2.5D * kr, dir.y * 0.5D * kr, dir.z * 2.5D * kr);
        }
    }

    private static class WardenInvestigateGoal extends Goal {
        private final WardenEntity warden;

        WardenInvestigateGoal(WardenEntity warden) {
            this.warden = warden;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return warden.getWardenState() == STATE_STANDING
                    && warden.getTarget() == null
                    && warden.disturbanceLocation != null;
        }

        @Override
        public void tick() {
            BlockPos pos = warden.disturbanceLocation;
            if (pos == null) return;
            warden.getLookControl().setLookAt(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
            if (!pos.closerThan(warden.position(), 2.0D)) {
                warden.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.7D);
            }
        }
    }
}

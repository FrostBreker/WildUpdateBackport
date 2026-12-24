package fr.frostbreker.wildupdate.entity.warden;

import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.wildupdate.block.SculkShriekerTileEntity;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModParticles;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.Block;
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
import net.minecraft.pathfinding.FlaggedPathPoint;
import net.minecraft.pathfinding.GroundPathNavigator;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathNavigator;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Direction;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.Hand;
import net.minecraft.util.IndirectEntityDamageSource;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.IServerWorld;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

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
    private int sniffCooldown;
    private int vibrationCooldown;
    private int touchCooldown;
    private int meleeCooldown;
    private int sonicBoomCooldown;
    private int sonicBoomActiveTicks;
    @Nullable
    private BlockPos disturbanceLocation;
    private int disturbanceTimer;
    private int recentProjectileTimer;
    private int particleTicks;
    private boolean vibrationOnItsWay;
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

    /** The anger at the target, or else the highest anger. */
    public int getActiveAnger() {
        LivingEntity target = this.getTarget();
        if (target != null) {
            return this.angerMap.getOrDefault(target.getUUID(), 0);
        }
        return this.angerMap.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    private boolean isDiggingOrEmerging() {
        byte state = this.getWardenState();
        return state == STATE_DIGGING || state == STATE_EMERGING;
    }

    @Override
    protected float getSoundVolume() {
        return 4.0F;
    }

    @Override
    protected float nextStep() {
        return this.moveDist + 0.55F;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, IWorldReader level) {
        return 0.0F;
    }

    @Override
    public boolean checkSpawnObstruction(IWorldReader level) {
        return super.checkSpawnObstruction(level)
                && level.noCollision(this, this.getType().getDimensions().makeBoundingBox(this.position()));
    }

    /** Height does not count in the length of a path. */
    @Override
    protected PathNavigator createNavigation(World level) {
        return new GroundPathNavigator(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxVisitedNodes) {
                this.nodeEvaluator = new WalkNodeProcessor() {
                    @Override
                    protected PathPoint getNode(int x, int y, int z) {
                        return this.nodes.computeIfAbsent(PathPoint.createHash(x, y, z), hash -> new FlatNode(x, y, z));
                    }
                };
                this.nodeEvaluator.setCanPassDoors(true);
                return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
            }
        };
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
        if (!this.isNoAi() && !this.level.isClientSide && this.touchCooldown <= 0) {
            this.touchCooldown = 20;
            this.increaseAngerAt(entity, 35, true);
            this.setDisturbanceLocation(entity.blockPosition());
        }
        super.doPush(entity);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (!this.level.isClientSide && !this.isNoAi() && !this.isDiggingOrEmerging()) {
            Entity attacker = source.getEntity();
            this.increaseAngerAt(attacker, AngerLevel.ANGRY.getMinimumAnger() + 20, false);
            if (this.getTarget() == null && attacker instanceof LivingEntity
                    && (!(source instanceof IndirectEntityDamageSource) || this.closerThan(((LivingEntity) attacker), 5.0D))) {
                LivingEntity living = (LivingEntity) attacker;
                this.setAttackTargetAndCooldown(living);
            }
        }
        return hurt;
    }

    private void setAttackTargetAndCooldown(LivingEntity target) {
        this.roarTarget = null;
        this.setTarget(target);
        this.sonicBoomCooldown = 200;
    }

    public boolean canTargetEntity(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity)) return false;
        LivingEntity living = (LivingEntity) entity;
        if (living.level != this.level || !living.isAlive() || living.isInvulnerable()) return false;
        if (living instanceof ArmorStandEntity || living instanceof WardenEntity) return false;
        if (living instanceof PlayerEntity && (((PlayerEntity) living).isCreative() || ((PlayerEntity) living).isSpectator())) return false;
        if (this.isAlliedTo(living)) return false;
        return this.level.getWorldBorder().isWithinBounds(living.getBoundingBox());
    }

    public void increaseAngerAt(@Nullable Entity entity, int amount, boolean playListeningSound) {
        if (this.isNoAi() || !this.canTargetEntity(entity)) {
            return;
        }
        this.resetDigCooldown();
        boolean targetIsPlayer = this.getTarget() instanceof PlayerEntity;
        int updated = Math.min(MAX_ANGER, this.angerMap.getOrDefault(entity.getUUID(), 0) + amount);
        this.angerMap.put(entity.getUUID(), updated);
        // An angering player comes before any other target.
        if (entity instanceof PlayerEntity && !targetIsPlayer && AngerLevel.byAnger(updated).isAngry()) {
            this.setTarget(null);
        }
        if (playListeningSound && this.getWardenState() != STATE_ROARING) {
            this.playSound(this.getAngerLevel().getListeningSound(), 10.0F, this.getVoicePitch());
        }
    }

    public int getAngerAt(Entity entity) {
        return this.angerMap.getOrDefault(entity.getUUID(), 0);
    }

    /** The main suspect: angering ones first, then players, then the highest anger. */
    @Nullable
    private LivingEntity getMainSuspect() {
        if (!(this.level instanceof ServerWorld)) {
            return null;
        }
        ServerWorld serverLevel = (ServerWorld) this.level;
        LivingEntity best = null;
        int bestAnger = 0;
        for (Map.Entry<UUID, Integer> entry : this.angerMap.entrySet()) {
            if (serverLevel.getEntity(entry.getKey()) instanceof LivingEntity && this.canTargetEntity(((LivingEntity) serverLevel.getEntity(entry.getKey())))) {
                LivingEntity living = (LivingEntity) serverLevel.getEntity(entry.getKey());
                int anger = entry.getValue();
                if (best == null || isBetterSuspect(living, anger, best, bestAnger)) {
                    best = living;
                    bestAnger = anger;
                }
            }
        }
        return best;
    }

    private static boolean isBetterSuspect(LivingEntity one, int anger, LivingEntity other, int otherAnger) {
        boolean angry = AngerLevel.byAnger(anger).isAngry();
        if (angry != AngerLevel.byAnger(otherAnger).isAngry()) {
            return angry;
        }
        if (one instanceof PlayerEntity != other instanceof PlayerEntity) {
            return one instanceof PlayerEntity;
        }
        return anger > otherAnger;
    }

    @Nullable
    public LivingEntity getEntityAngryAt() {
        return this.getAngerLevel().isAngry() ? this.getMainSuspect() : null;
    }

    /** Once the cooldown is over, nothing keeps the warden from digging. */
    private void resetDigCooldown() {
        if (this.digCooldown > 0) {
            this.digCooldown = DIG_COOLDOWN_TICKS;
        }
    }

    public void setDisturbanceLocation(BlockPos pos) {
        if (!this.level.getWorldBorder().isWithinBounds(pos) || this.getTarget() != null || this.getEntityAngryAt() != null) {
            return;
        }
        this.resetDigCooldown();
        this.sniffCooldown = 100;
        this.disturbanceLocation = pos.immutable();
        this.disturbanceTimer = 100;
        this.getNavigation().stop();
    }

    @Nullable
    public BlockPos getDisturbanceLocation() {
        return this.disturbanceLocation;
    }

    /** Whether a vibration made by this entity (null: made by none) can start its way to the warden. */
    public boolean canHear(@Nullable Entity cause) {
        return !this.isNoAi() && !this.isDeadOrDying() && !this.removed && this.vibrationCooldown <= 0
                && !this.vibrationOnItsWay && !this.isDiggingOrEmerging()
                && (!(cause instanceof LivingEntity) || this.canTargetEntity(cause));
    }

    public void setVibrationOnItsWay(boolean onItsWay) {
        this.vibrationOnItsWay = onItsWay;
    }

    /** A vibration arrives; the owner is that of the projectile that made it, or null. */
    public void onVibrationHeard(BlockPos pos, @Nullable Entity source, @Nullable Entity projectileOwner) {
        if (this.isDeadOrDying() || this.removed) {
            return;
        }
        this.vibrationCooldown = 40;
        this.level.broadcastEntityEvent(this, (byte) 61);
        this.playSound(ModSounds.WARDEN_TENDRIL_CLICKS.get(), 5.0F, this.getVoicePitch());
        BlockPos disturbance = pos;
        if (projectileOwner != null) {
            // The first projectile is a diversion; a second one within five seconds gives its shooter away.
            if (this.closerThan(projectileOwner, 30.0D)) {
                if (this.recentProjectileTimer > 0) {
                    if (this.canTargetEntity(projectileOwner)) {
                        disturbance = projectileOwner.blockPosition();
                    }
                    this.increaseAngerAt(projectileOwner, 35, true);
                } else {
                    this.increaseAngerAt(projectileOwner, 10, true);
                }
            }
            this.recentProjectileTimer = 100;
        } else {
            this.increaseAngerAt(source, 35, true);
        }
        if (!this.getAngerLevel().isAngry()) {
            LivingEntity suspect = this.getMainSuspect();
            if (projectileOwner != null || suspect == null || suspect == source) {
                this.setDisturbanceLocation(disturbance);
            }
        }
    }

    @Override
    public ILivingEntityData finalizeSpawn(IServerWorld level, DifficultyInstance difficulty, SpawnReason spawnType,
                                        @Nullable ILivingEntityData data, @Nullable CompoundNBT tag) {
        this.digCooldown = DIG_COOLDOWN_TICKS;
        if (spawnType == SpawnReason.TRIGGERED) {
            this.setWardenState(STATE_EMERGING);
            this.stateTicks = EMERGE_DURATION;
            this.playSound(ModSounds.WARDEN_AGITATED.get(), 5.0F, 1.0F);
            this.playSound(ModSounds.WARDEN_EMERGE.get(), 5.0F, 1.0F);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, data, tag);
    }

    /** Twenty tries within 5 blocks, on the highest full block between 6 blocks above and 6 blocks below. */
    public static boolean trySummonWarden(ServerWorld level, BlockPos shriekerPos) {
        for (int attempt = 0; attempt < 20; attempt++) {
            BlockPos.Mutable pos = shriekerPos.mutable().move(
                    level.random.nextInt(11) - 5, 6, level.random.nextInt(11) - 5);
            if (!level.getWorldBorder().isWithinBounds(pos) || !moveToFloor(level, pos)) {
                continue;
            }
            WardenEntity warden = ModEntities.WARDEN.get().create(level, null, null, null, pos, SpawnReason.TRIGGERED, false, false);
            if (warden == null) {
                continue;
            }
            if (warden.checkSpawnRules(level, SpawnReason.TRIGGERED) && warden.checkSpawnObstruction(level)) {
                level.addFreshEntityWithPassengers(warden);
                return true;
            }
            warden.remove();
        }
        return false;
    }

    private static boolean moveToFloor(ServerWorld level, BlockPos.Mutable pos) {
        for (int i = 0; i <= 12; i++) {
            BlockPos above = pos.immutable();
            pos.move(Direction.DOWN);
            if (level.getBlockState(above).getCollisionShape(level, above).isEmpty()
                    && Block.isFaceFull(level.getBlockState(pos).getCollisionShape(level, pos), Direction.UP)) {
                pos.move(Direction.UP);
                return true;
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
        if (this.particleTicks++ >= 90) {
            return;
        }
        BlockState state = this.getBlockStateOn();
        if (state.getRenderShape() != BlockRenderType.INVISIBLE) {
            for (int i = 0; i < 30; i++) {
                this.level.addParticle(new BlockParticleData(ParticleTypes.BLOCK, state),
                        this.getX() + (this.random.nextFloat() - 0.5F) * 1.4F, this.getY(),
                        this.getZ() + (this.random.nextFloat() - 0.5F) * 1.4F, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    private void tickServer() {
        ServerWorld serverLevel = (ServerWorld) this.level;

        // Darkness aura every 120 ticks within 20 blocks
        if ((this.tickCount + this.getId()) % 120 == 0 && !this.isNoAi()) {
            SculkShriekerTileEntity.applyDarknessAround(serverLevel, this.position(), this, 20);
        }

        // Anger decay & sync every 20 ticks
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
        if (this.recentProjectileTimer > 0) this.recentProjectileTimer--;
        if (this.sniffCooldown > 0) this.sniffCooldown--;
        if (this.isPersistenceRequired() || this.requiresCustomPersistence()) {
            this.resetDigCooldown();
        }
        if (this.digCooldown > 0) this.digCooldown--;
        if (this.isNoAi() || this.isDeadOrDying()) {
            return;
        }
        this.tickSonicBoom(serverLevel);

        switch (this.getWardenState()) {
            case STATE_EMERGING: {
                this.getNavigation().stop();
                if (--this.stateTicks <= 0) {
                    this.setWardenState(STATE_STANDING);
                }
                break;
            }
            case STATE_DIGGING: {
                this.getNavigation().stop();
                if (--this.stateTicks <= 0) {
                    this.remove();
                }
                break;
            }
            case STATE_ROARING:
                this.tickRoar();
                break;
            case STATE_SNIFFING:
                this.tickSniff(serverLevel);
                break;
            default:
                this.tickStanding(serverLevel);
                break;
        }
    }

    private void tickRoar() {
        this.getNavigation().stop();
        if (this.roarTarget != null) {
            this.getLookControl().setLookAt(this.roarTarget, 45.0F, 90.0F);
        }
        if (this.stateTicks == ROAR_DURATION - 25) {
            this.playSound(ModSounds.WARDEN_ROAR.get(), 3.0F, 1.0F);
        }
        if (--this.stateTicks <= 0) {
            this.setWardenState(STATE_STANDING);
            if (this.roarTarget != null && this.getTarget() == null) {
                this.setAttackTargetAndCooldown(this.roarTarget);
            }
            this.roarTarget = null;
        }
    }

    private boolean tryRoar() {
        LivingEntity suspect = this.getTarget() == null ? this.getEntityAngryAt() : null;
        if (suspect == null) {
            return false;
        }
        this.roarTarget = suspect;
        this.getNavigation().stop();
        this.setWardenState(STATE_ROARING);
        this.stateTicks = ROAR_DURATION;
        this.increaseAngerAt(suspect, 20, false);
        return true;
    }

    private void tickSniff(ServerWorld serverLevel) {
        if (this.getTarget() != null) {
            this.setWardenState(STATE_STANDING);
            return;
        }
        if (this.tryRoar()) {
            return;
        }
        this.getNavigation().stop();
        if (--this.stateTicks > 0) {
            return;
        }
        this.setWardenState(STATE_STANDING);
        LivingEntity smelled = this.getNearestAttackable(serverLevel);
        if (smelled != null) {
            if (this.closerThan(smelled, 6.0D, 20.0D)) {
                this.increaseAngerAt(smelled, 35, true);
            }
            if (this.disturbanceLocation == null) {
                this.setDisturbanceLocation(smelled.blockPosition());
            }
        }
    }

    private void tickStanding(ServerWorld serverLevel) {
        LivingEntity target = this.getTarget();
        if (target == null && this.digCooldown <= 0 && (this.getNavigation().isDone() || this.isPassenger())) {
            this.stopRiding();
            if (this.isOnGround()) {
                this.setWardenState(STATE_DIGGING);
                this.stateTicks = DIG_DURATION;
                this.playSound(ModSounds.WARDEN_DIG.get(), 5.0F, 1.0F);
            } else if (this.isInWater() || this.isInLava()) {
                this.playSound(ModSounds.WARDEN_AGITATED.get(), 5.0F, 1.0F);
                this.remove();
            }
            return;
        }
        if (this.tryRoar()) {
            return;
        }
        if (target != null) {
            this.resetDigCooldown();
            if (!this.canTargetEntity(target)) {
                this.angerMap.remove(target.getUUID());
                this.setTarget(null);
            } else if (!this.getAngerLevel().isAngry()) {
                this.setTarget(null);
            }
        } else if (this.sniffCooldown <= 0 && this.disturbanceLocation == null && this.tickCount % 20 == 0
                && this.getNearestAttackable(serverLevel) != null) {
            this.getNavigation().stop();
            this.setWardenState(STATE_SNIFFING);
            this.stateTicks = SNIFF_DURATION;
            this.sniffCooldown = 100 + this.random.nextInt(101);
            this.playSound(ModSounds.WARDEN_SNIFF.get(), 5.0F, 1.0F);
        }
    }

    /** The closest player within 24 blocks, or else the closest other mob. */
    @Nullable
    private LivingEntity getNearestAttackable(ServerWorld serverLevel) {
        LivingEntity best = null;
        for (LivingEntity living : serverLevel.getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(24.0D), this::canTargetEntity)) {
            boolean player = living instanceof PlayerEntity;
            if (best == null || player && !(best instanceof PlayerEntity)
                    || player == best instanceof PlayerEntity && this.distanceToSqr(living) < this.distanceToSqr(best)) {
                best = living;
            }
        }
        return best;
    }

    private boolean closerThan(Entity entity, double horizontal, double vertical) {
        double dx = entity.getX() - this.getX();
        double dz = entity.getZ() - this.getZ();
        return dx * dx + dz * dz < horizontal * horizontal && Math.abs(entity.getY() - this.getY()) < vertical;
    }

    private void tickSonicBoom(ServerWorld serverLevel) {
        LivingEntity target = this.getTarget();
        if (this.sonicBoomActiveTicks > 0) {
            if (target != null) {
                this.getLookControl().setLookAt(target.position());
            }
            this.sonicBoomActiveTicks--;
            if (this.sonicBoomActiveTicks == SONIC_BOOM_DURATION - SONIC_BOOM_FIRE_TICK
                    && this.canTargetEntity(target) && this.closerThan(target, 15.0D, 20.0D)) {
                this.fireSonicBoom(serverLevel, target);
            }
            if (this.sonicBoomActiveTicks == 0) {
                this.sonicBoomCooldown = 40;
            }
        } else if (target != null && this.sonicBoomCooldown <= 0 && this.getWardenState() == STATE_STANDING
                && this.closerThan(target, 15.0D, 20.0D)) {
            this.sonicBoomActiveTicks = SONIC_BOOM_DURATION;
            this.meleeCooldown = SONIC_BOOM_DURATION;
            serverLevel.broadcastEntityEvent(this, (byte) 62);
            this.playSound(ModSounds.WARDEN_SONIC_CHARGE.get(), 3.0F, 1.0F);
        }
    }

    private void fireSonicBoom(ServerWorld serverLevel, LivingEntity target) {
        Vector3d origin = this.position().add(0.0D, 1.6D, 0.0D);
        Vector3d way = target.getEyePosition(1.0F).subtract(origin);
        Vector3d direction = way.normalize();
        int steps = MathHelper.floor(way.length()) + 7;
        for (int i = 1; i < steps; i++) {
            Vector3d pos = origin.add(direction.scale(i));
            serverLevel.sendParticles(ModParticles.SONIC_BOOM.get(), pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        this.playSound(ModSounds.WARDEN_SONIC_BOOM.get(), 3.0F, 1.0F);
        // The boom ignores enchantments but not Resistance; 1.18.2 can only ignore both.
        EffectInstance resistance = target.getEffect(Effects.DAMAGE_RESISTANCE);
        float damage = resistance == null ? 10.0F : 10.0F * Math.max(0, 25 - (resistance.getAmplifier() + 1) * 5) / 25.0F;
        target.hurt(sonicBoomDamage(this), damage);
        double push = 1.0D - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        target.push(direction.x * 2.5D * push, direction.y * 0.5D * push, direction.z * 2.5D * push);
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
            this.particleTicks = 0;
            this.emergeAnimationState.stop();
            this.diggingAnimationState.stop();
            this.roarAnimationState.stop();
            this.sniffAnimationState.stop();
            switch (state) {
                case STATE_EMERGING:
                    this.emergeAnimationState.start(this.tickCount);
                    break;
                case STATE_DIGGING:
                    this.diggingAnimationState.start(this.tickCount);
                    break;
                case STATE_ROARING:
                    this.roarAnimationState.start(this.tickCount);
                    break;
                case STATE_SNIFFING:
                    this.sniffAnimationState.start(this.tickCount);
                    break;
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
        boolean blocking = target instanceof PlayerEntity && ((PlayerEntity) target).isBlocking();
        boolean hurt = super.doHurtTarget(target);
        if (blocking) {
            ((PlayerEntity) target).disableShield(true);
        }
        return hurt;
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

    private static class FlatNode extends PathPoint {
        FlatNode(int x, int y, int z) {
            super(x, y, z);
        }

        @Override
        public float distanceTo(PathPoint other) {
            if (other instanceof FlaggedPathPoint) {
                return super.distanceTo(other);
            }
            float dx = other.x - this.x;
            float dz = other.z - this.z;
            return MathHelper.sqrt(dx * dx + dz * dz);
        }
    }

    private static class WardenCombatGoal extends Goal {
        private final WardenEntity warden;
        private int pathTicks;

        WardenCombatGoal(WardenEntity warden) {
            this.warden = warden;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.warden.getTarget();
            return this.warden.getWardenState() == STATE_STANDING && target != null && target.isAlive();
        }

        @Override
        public void start() {
            this.pathTicks = 0;
        }

        @Override
        public void stop() {
            this.warden.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = this.warden.getTarget();
            if (target == null) {
                return;
            }
            this.warden.getLookControl().setLookAt(target, 45.0F, 90.0F);
            float width = this.warden.getBbWidth() * 2.0F;
            boolean inReach = this.warden.distanceToSqr(target) <= width * width + target.getBbWidth()
                    && this.warden.getSensing().canSee(target);
            if (inReach) {
                this.warden.getNavigation().stop();
                if (this.warden.meleeCooldown <= 0) {
                    this.warden.swing(Hand.MAIN_HAND);
                    this.warden.doHurtTarget(target);
                    this.warden.meleeCooldown = 18;
                }
            } else if (--this.pathTicks <= 0) {
                this.pathTicks = 5;
                this.warden.getNavigation().moveTo(target, 1.2D);
            }
        }
    }

    /** Walks to the last disturbance, for five seconds at most. */
    private static class WardenInvestigateGoal extends Goal {
        private final WardenEntity warden;
        private int pathTicks;

        WardenInvestigateGoal(WardenEntity warden) {
            this.warden = warden;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return this.warden.getWardenState() == STATE_STANDING && this.warden.getTarget() == null
                    && this.warden.disturbanceLocation != null;
        }

        @Override
        public void start() {
            this.pathTicks = 0;
        }

        @Override
        public void stop() {
            this.warden.getNavigation().stop();
        }

        @Override
        public void tick() {
            BlockPos pos = this.warden.disturbanceLocation;
            if (pos == null) {
                return;
            }
            this.warden.getLookControl().setLookAt(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 45.0F, 90.0F);
            if (pos.closerThan(this.warden.position(), 2.0D)) {
                this.warden.getNavigation().stop();
            } else if (--this.pathTicks <= 0) {
                this.pathTicks = 5;
                this.warden.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.7D);
            }
        }
    }
}

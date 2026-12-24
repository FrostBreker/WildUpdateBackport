package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.tileentity.TileSculkShrieker;
import fr.frostbreker.wildupdate.util.WildParticle;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class EntityWarden extends EntityMob {
    private static final DataParameter<Integer> CLIENT_ANGER_LEVEL =
            EntityDataManager.createKey(EntityWarden.class, DataSerializers.VARINT);
    private static final DataParameter<Byte> DATA_WARDEN_STATE =
            EntityDataManager.createKey(EntityWarden.class, DataSerializers.BYTE);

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
    private EntityLivingBase roarTarget;

    public EntityWarden(World world) {
        super(world);
        this.experienceValue = 5;
        this.isImmuneToFire = true;
        this.applySize();
        this.setPathPriority(PathNodeType.LAVA, 8.0F);
        this.setPathPriority(PathNodeType.DAMAGE_FIRE, 0.0F);
        this.setPathPriority(PathNodeType.DANGER_FIRE, 0.0F);
        this.setPathPriority(PathNodeType.DAMAGE_OTHER, 8.0F);
        ((PathNavigateGround) this.getNavigator()).setCanSwim(true);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(500.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3D);
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(30.0D);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(24.0D);
    }

    /** A warden in the ground is one block high. */
    private void applySize() {
        this.setSize(0.9F, this.isDiggingOrEmerging() ? 1.0F : 2.9F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(CLIENT_ANGER_LEVEL, 0);
        this.dataManager.register(DATA_WARDEN_STATE, STATE_STANDING);
    }

    public byte getWardenState() {
        return this.dataManager.get(DATA_WARDEN_STATE);
    }

    public void setWardenState(byte state) {
        this.dataManager.set(DATA_WARDEN_STATE, state);
        this.applySize();
    }

    public int getClientAngerLevel() {
        return this.dataManager.get(CLIENT_ANGER_LEVEL);
    }

    public AngerLevel getAngerLevel() {
        return AngerLevel.byAnger(this.getActiveAnger());
    }

    /** The anger at the target, or else the highest anger. */
    public int getActiveAnger() {
        EntityLivingBase target = this.getAttackTarget();
        if (target != null) {
            return this.angerMap.getOrDefault(target.getUniqueID(), 0);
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
    public float getBlockPathWeight(BlockPos pos) {
        return 0.0F;
    }

    @Override
    protected boolean isValidLightLevel() {
        return true;
    }

    /** Height does not count in the length of a path. */
    @Override
    protected PathNavigate createNavigator(World level) {
        return new PathNavigateGround(this, level) {
            @Override
            protected PathFinder getPathFinder() {
                this.nodeProcessor = new WalkNodeProcessor() {
                    @Override
                    protected PathPoint openPoint(int x, int y, int z) {
                        int hash = PathPoint.makeHash(x, y, z);
                        PathPoint point = this.pointMap.lookup(hash);
                        if (point == null) {
                            point = new FlatNode(x, y, z);
                            this.pointMap.addKey(hash, point);
                        }
                        return point;
                    }
                };
                this.nodeProcessor.setCanEnterDoors(true);
                return new PathFinder(this.nodeProcessor);
            }
        };
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new WardenCombatGoal(this));
        this.tasks.addTask(2, new WardenInvestigateGoal(this));
        this.tasks.addTask(3, new EntityAIWander(this, 0.5D));
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected boolean canBeRidden(Entity vehicle) {
        return false;
    }

    @Override
    public boolean isEntityInvulnerable(DamageSource source) {
        byte state = this.getWardenState();
        if ((state == STATE_DIGGING || state == STATE_EMERGING) && !source.canHarmInCreative()) {
            return true;
        }
        return super.isEntityInvulnerable(source);
    }

    @Override
    public boolean isImmuneToExplosions() {
        byte state = this.getWardenState();
        return state == STATE_DIGGING || state == STATE_EMERGING;
    }

    @Override
    public boolean canBePushed() {
        byte state = this.getWardenState();
        return state != STATE_DIGGING && state != STATE_EMERGING && super.canBePushed();
    }

    @Override
    protected void collideWithEntity(Entity entity) {
        if (!this.isAIDisabled() && !this.world.isRemote && this.touchCooldown <= 0) {
            this.touchCooldown = 20;
            this.increaseAngerAt(entity, 35, true);
            this.setDisturbanceLocation(entity.getPosition());
        }
        super.collideWithEntity(entity);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (!this.world.isRemote && !this.isAIDisabled() && !this.isDiggingOrEmerging()) {
            Entity attacker = source.getTrueSource();
            this.increaseAngerAt(attacker, AngerLevel.ANGRY.getMinimumAnger() + 20, false);
            if (this.getAttackTarget() == null && attacker instanceof EntityLivingBase
                    && (source.getImmediateSource() == attacker || this.getDistanceSq(attacker) < 5.0D * 5.0D)) {
                EntityLivingBase living = (EntityLivingBase) attacker;
                this.setAttackTargetAndCooldown(living);
            }
        }
        return hurt;
    }

    private void setAttackTargetAndCooldown(EntityLivingBase target) {
        this.roarTarget = null;
        this.setAttackTarget(target);
        this.sonicBoomCooldown = 200;
    }

    public boolean canTargetEntity(@Nullable Entity entity) {
        if (!(entity instanceof EntityLivingBase)) return false;
        EntityLivingBase living = (EntityLivingBase) entity;
        if (living.world != this.world || !living.isEntityAlive() || living.getIsInvulnerable()) return false;
        if (living instanceof EntityArmorStand || living instanceof EntityWarden) return false;
        if (living instanceof EntityPlayer && (((EntityPlayer) living).capabilities.isCreativeMode || ((EntityPlayer) living).isSpectator())) return false;
        if (this.isOnSameTeam(living)) return false;
        return this.world.getWorldBorder().contains(living.getEntityBoundingBox());
    }

    public void increaseAngerAt(@Nullable Entity entity, int amount, boolean playListeningSound) {
        if (this.isAIDisabled() || !this.canTargetEntity(entity)) {
            return;
        }
        this.resetDigCooldown();
        boolean targetIsPlayer = this.getAttackTarget() instanceof EntityPlayer;
        int updated = Math.min(MAX_ANGER, this.angerMap.getOrDefault(entity.getUniqueID(), 0) + amount);
        this.angerMap.put(entity.getUniqueID(), updated);
        // An angering player comes before any other target.
        if (entity instanceof EntityPlayer && !targetIsPlayer && AngerLevel.byAnger(updated).isAngry()) {
            this.setAttackTarget(null);
        }
        if (playListeningSound && this.getWardenState() != STATE_ROARING) {
            this.playSound(this.getAngerLevel().getListeningSound(), 10.0F, this.getSoundPitch());
        }
    }

    public int getAngerAt(Entity entity) {
        return this.angerMap.getOrDefault(entity.getUniqueID(), 0);
    }

    /** The main suspect: angering ones first, then players, then the highest anger. */
    @Nullable
    private EntityLivingBase getMainSuspect() {
        if (!(this.world instanceof WorldServer)) {
            return null;
        }
        WorldServer serverLevel = (WorldServer) this.world;
        EntityLivingBase best = null;
        int bestAnger = 0;
        for (Map.Entry<UUID, Integer> entry : this.angerMap.entrySet()) {
            if (serverLevel.getEntityFromUuid(entry.getKey()) instanceof EntityLivingBase && this.canTargetEntity(((EntityLivingBase) serverLevel.getEntityFromUuid(entry.getKey())))) {
                EntityLivingBase living = (EntityLivingBase) serverLevel.getEntityFromUuid(entry.getKey());
                int anger = entry.getValue();
                if (best == null || isBetterSuspect(living, anger, best, bestAnger)) {
                    best = living;
                    bestAnger = anger;
                }
            }
        }
        return best;
    }

    private static boolean isBetterSuspect(EntityLivingBase one, int anger, EntityLivingBase other, int otherAnger) {
        boolean angry = AngerLevel.byAnger(anger).isAngry();
        if (angry != AngerLevel.byAnger(otherAnger).isAngry()) {
            return angry;
        }
        if (one instanceof EntityPlayer != other instanceof EntityPlayer) {
            return one instanceof EntityPlayer;
        }
        return anger > otherAnger;
    }

    @Nullable
    public EntityLivingBase getEntityAngryAt() {
        return this.getAngerLevel().isAngry() ? this.getMainSuspect() : null;
    }

    /** Once the cooldown is over, nothing keeps the warden from digging. */
    private void resetDigCooldown() {
        if (this.digCooldown > 0) {
            this.digCooldown = DIG_COOLDOWN_TICKS;
        }
    }

    public void setDisturbanceLocation(BlockPos pos) {
        if (!this.world.getWorldBorder().contains(pos) || this.getAttackTarget() != null || this.getEntityAngryAt() != null) {
            return;
        }
        this.resetDigCooldown();
        this.sniffCooldown = 100;
        this.disturbanceLocation = pos.toImmutable();
        this.disturbanceTimer = 100;
        this.getNavigator().clearPath();
    }

    @Nullable
    public BlockPos getDisturbanceLocation() {
        return this.disturbanceLocation;
    }

    /** Whether a vibration made by this entity (null: made by none) can start its way to the warden. */
    public boolean canHear(@Nullable Entity cause) {
        return !this.isAIDisabled() && !(this.getHealth() <= 0.0F) && !this.isDead && this.vibrationCooldown <= 0
                && !this.vibrationOnItsWay && !this.isDiggingOrEmerging()
                && (!(cause instanceof EntityLivingBase) || this.canTargetEntity(cause));
    }

    public void setVibrationOnItsWay(boolean onItsWay) {
        this.vibrationOnItsWay = onItsWay;
    }

    /** A vibration arrives; the owner is that of the projectile that made it, or null. */
    public void onVibrationHeard(BlockPos pos, @Nullable Entity source, @Nullable Entity projectileOwner) {
        if ((this.getHealth() <= 0.0F) || this.isDead) {
            return;
        }
        this.vibrationCooldown = 40;
        this.world.setEntityState(this, (byte) 61);
        this.playSound(ModSounds.WARDEN_TENDRIL_CLICKS, 5.0F, this.getSoundPitch());
        BlockPos disturbance = pos;
        if (projectileOwner != null) {
            // The first projectile is a diversion; a second one within five seconds gives its shooter away.
            if (this.getDistanceSq(projectileOwner) < 30.0D * 30.0D) {
                if (this.recentProjectileTimer > 0) {
                    if (this.canTargetEntity(projectileOwner)) {
                        disturbance = projectileOwner.getPosition();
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
            EntityLivingBase suspect = this.getMainSuspect();
            if (projectileOwner != null || suspect == null || suspect == source) {
                this.setDisturbanceLocation(disturbance);
            }
        }
    }

    /** Climbs out of the ground at the call of a shrieker. */
    private void emerge() {
        this.setWardenState(STATE_EMERGING);
        this.stateTicks = EMERGE_DURATION;
        this.playSound(ModSounds.WARDEN_AGITATED, 5.0F, 1.0F);
        this.playSound(ModSounds.WARDEN_EMERGE, 5.0F, 1.0F);
    }

    /** Twenty tries within 5 blocks, on the highest full block between 6 blocks above and 6 blocks below. */
    public static boolean trySummonWarden(WorldServer level, BlockPos shriekerPos) {
        for (int attempt = 0; attempt < 20; attempt++) {
            BlockPos pos = findFloor(level, shriekerPos.add(level.rand.nextInt(11) - 5, 6, level.rand.nextInt(11) - 5));
            if (pos == null || !level.getWorldBorder().contains(pos)) {
                continue;
            }
            EntityWarden warden = new EntityWarden(level);
            warden.setLocationAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.rand.nextFloat() * 360.0F, 0.0F);
            // The whole body must fit, not only the part that sticks out at first.
            if (!level.getCollisionBoxes(warden, warden.getEntityBoundingBox()).isEmpty() || level.containsAnyLiquid(warden.getEntityBoundingBox())) {
                continue;
            }
            warden.onInitialSpawn(level.getDifficultyForLocation(pos), null);
            warden.emerge();
            level.spawnEntity(warden);
            return true;
        }
        return false;
    }

    @Nullable
    private static BlockPos findFloor(WorldServer level, BlockPos top) {
        BlockPos pos = top;
        for (int i = 0; i <= 12; i++) {
            BlockPos below = pos.down();
            if (level.getBlockState(pos).getCollisionBoundingBox(level, pos) == null && level.getBlockState(below).isSideSolid(level, below, EnumFacing.UP)) {
                return pos;
            }
            pos = below;
        }
        return null;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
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
            this.emergeAnimationState.startIfStopped(this.ticksExisted);
            spawnDiggingParticles();
        } else {
            this.emergeAnimationState.stop();
        }
        if (state == STATE_DIGGING) {
            this.diggingAnimationState.startIfStopped(this.ticksExisted);
            spawnDiggingParticles();
        } else {
            this.diggingAnimationState.stop();
        }
        if (state == STATE_ROARING) {
            this.roarAnimationState.startIfStopped(this.ticksExisted);
        } else {
            this.roarAnimationState.stop();
        }
        if (state == STATE_SNIFFING) {
            this.sniffAnimationState.startIfStopped(this.ticksExisted);
        } else {
            this.sniffAnimationState.stop();
        }

        int heartDelay = 40 - MathHelper.floor(MathHelper.clamp(this.getClientAngerLevel() / 80.0F, 0.0F, 1.0F) * 30.0F);
        if (this.ticksExisted % Math.max(10, heartDelay) == 0) {
            this.heartAnimation = 10;
            if (!this.isSilent()) {
                this.world.playSound(this.posX, this.posY, this.posZ,
                        ModSounds.WARDEN_HEARTBEAT, this.getSoundCategory(), 5.0F, this.getSoundPitch(), false);
            }
        }
    }

    private void spawnDiggingParticles() {
        if (this.particleTicks++ >= 90) {
            return;
        }
        IBlockState state = this.world.getBlockState(new BlockPos(this.posX, this.posY - 0.2D, this.posZ));
        if (state.getRenderType() != EnumBlockRenderType.INVISIBLE) {
            for (int i = 0; i < 30; i++) {
                this.world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, this.posX + (this.rand.nextFloat() - 0.5F) * 1.4F, this.posY,
                        this.posZ + (this.rand.nextFloat() - 0.5F) * 1.4F, 0.0D, 0.0D, 0.0D, Block.getStateId(state));
            }
        }
    }

    private void tickServer() {
        WorldServer serverLevel = (WorldServer) this.world;

        // Darkness aura every 120 ticks within 20 blocks
        if ((this.ticksExisted + this.getEntityId()) % 120 == 0 && !this.isAIDisabled()) {
            TileSculkShrieker.applyDarknessAround(serverLevel, this.getPositionVector(), this, 20);
        }

        // Anger decay & sync every 20 ticks
        if (this.ticksExisted % 20 == 0) {
            Iterator<Map.Entry<UUID, Integer>> it = this.angerMap.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> entry = it.next();
                int next = entry.getValue() - 1;
                Entity e = serverLevel.getEntityFromUuid(entry.getKey());
                if (next <= 0 || (e != null && !canTargetEntity(e))) {
                    it.remove();
                } else {
                    entry.setValue(next);
                }
            }
            this.dataManager.set(CLIENT_ANGER_LEVEL, this.getActiveAnger());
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
        if (this.isNoDespawnRequired()) {
            this.resetDigCooldown();
        }
        if (this.digCooldown > 0) this.digCooldown--;
        if (this.isAIDisabled() || (this.getHealth() <= 0.0F)) {
            return;
        }
        this.tickSonicBoom(serverLevel);

        switch (this.getWardenState()) {
            case STATE_EMERGING: {
                this.getNavigator().clearPath();
                if (--this.stateTicks <= 0) {
                    this.setWardenState(STATE_STANDING);
                }
                break;
            }
            case STATE_DIGGING: {
                this.getNavigator().clearPath();
                if (--this.stateTicks <= 0) {
                    this.setDead();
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
        this.getNavigator().clearPath();
        if (this.roarTarget != null) {
            this.getLookHelper().setLookPositionWithEntity(this.roarTarget, 45.0F, 90.0F);
        }
        if (this.stateTicks == ROAR_DURATION - 25) {
            this.playSound(ModSounds.WARDEN_ROAR, 3.0F, 1.0F);
        }
        if (--this.stateTicks <= 0) {
            this.setWardenState(STATE_STANDING);
            if (this.roarTarget != null && this.getAttackTarget() == null) {
                this.setAttackTargetAndCooldown(this.roarTarget);
            }
            this.roarTarget = null;
        }
    }

    private boolean tryRoar() {
        EntityLivingBase suspect = this.getAttackTarget() == null ? this.getEntityAngryAt() : null;
        if (suspect == null) {
            return false;
        }
        this.roarTarget = suspect;
        this.getNavigator().clearPath();
        this.setWardenState(STATE_ROARING);
        this.stateTicks = ROAR_DURATION;
        this.increaseAngerAt(suspect, 20, false);
        return true;
    }

    private void tickSniff(WorldServer serverLevel) {
        if (this.getAttackTarget() != null) {
            this.setWardenState(STATE_STANDING);
            return;
        }
        if (this.tryRoar()) {
            return;
        }
        this.getNavigator().clearPath();
        if (--this.stateTicks > 0) {
            return;
        }
        this.setWardenState(STATE_STANDING);
        EntityLivingBase smelled = this.getNearestAttackable(serverLevel);
        if (smelled != null) {
            if (this.closerThan(smelled, 6.0D, 20.0D)) {
                this.increaseAngerAt(smelled, 35, true);
            }
            if (this.disturbanceLocation == null) {
                this.setDisturbanceLocation(smelled.getPosition());
            }
        }
    }

    private void tickStanding(WorldServer serverLevel) {
        EntityLivingBase target = this.getAttackTarget();
        if (target == null && this.digCooldown <= 0 && (this.getNavigator().noPath() || this.isRiding())) {
            this.dismountRidingEntity();
            if (this.onGround) {
                this.setWardenState(STATE_DIGGING);
                this.stateTicks = DIG_DURATION;
                this.playSound(ModSounds.WARDEN_DIG, 5.0F, 1.0F);
            } else if (this.isInWater() || this.isInLava()) {
                this.playSound(ModSounds.WARDEN_AGITATED, 5.0F, 1.0F);
                this.setDead();
            }
            return;
        }
        if (this.tryRoar()) {
            return;
        }
        if (target != null) {
            this.resetDigCooldown();
            if (!this.canTargetEntity(target)) {
                this.angerMap.remove(target.getUniqueID());
                this.setAttackTarget(null);
            } else if (!this.getAngerLevel().isAngry()) {
                this.setAttackTarget(null);
            }
        } else if (this.sniffCooldown <= 0 && this.disturbanceLocation == null && this.ticksExisted % 20 == 0
                && this.getNearestAttackable(serverLevel) != null) {
            this.getNavigator().clearPath();
            this.setWardenState(STATE_SNIFFING);
            this.stateTicks = SNIFF_DURATION;
            this.sniffCooldown = 100 + this.rand.nextInt(101);
            this.playSound(ModSounds.WARDEN_SNIFF, 5.0F, 1.0F);
        }
    }

    /** The closest player within 24 blocks, or else the closest other mob. */
    @Nullable
    private EntityLivingBase getNearestAttackable(WorldServer serverLevel) {
        EntityLivingBase best = null;
        for (EntityLivingBase living : serverLevel.getEntitiesWithinAABB(EntityLivingBase.class,
                this.getEntityBoundingBox().grow(24.0D), this::canTargetEntity)) {
            boolean player = living instanceof EntityPlayer;
            if (best == null || player && !(best instanceof EntityPlayer)
                    || player == best instanceof EntityPlayer && this.getDistanceSq(living) < this.getDistanceSq(best)) {
                best = living;
            }
        }
        return best;
    }

    private boolean closerThan(Entity entity, double horizontal, double vertical) {
        double dx = entity.posX - this.posX;
        double dz = entity.posZ - this.posZ;
        return dx * dx + dz * dz < horizontal * horizontal && Math.abs(entity.posY - this.posY) < vertical;
    }

    private void tickSonicBoom(WorldServer serverLevel) {
        EntityLivingBase target = this.getAttackTarget();
        if (this.sonicBoomActiveTicks > 0) {
            if (target != null) {
                this.getLookHelper().setLookPosition(target.posX, target.posY, target.posZ, this.getHorizontalFaceSpeed(), this.getVerticalFaceSpeed());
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
            serverLevel.setEntityState(this, (byte) 62);
            this.playSound(ModSounds.WARDEN_SONIC_CHARGE, 3.0F, 1.0F);
        }
    }

    private void fireSonicBoom(WorldServer serverLevel, EntityLivingBase target) {
        Vec3d origin = this.getPositionVector().add(0.0D, 1.6D, 0.0D);
        Vec3d way = target.getPositionEyes(1.0F).subtract(origin);
        Vec3d direction = way.normalize();
        int steps = MathHelper.floor(way.length()) + 7;
        for (int i = 1; i < steps; i++) {
            Vec3d pos = origin.add(direction.scale(i));
            WildNetwork.sendParticles(serverLevel, WildParticle.SONIC_BOOM, pos.x, pos.y, pos.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        this.playSound(ModSounds.WARDEN_SONIC_BOOM, 3.0F, 1.0F);
        // The boom ignores enchantments but not Resistance; 1.12 can only ignore both.
        PotionEffect resistance = target.getActivePotionEffect(MobEffects.RESISTANCE);
        float damage = resistance == null ? 10.0F : 10.0F * Math.max(0, 25 - (resistance.getAmplifier() + 1) * 5) / 25.0F;
        target.attackEntityFrom(sonicBoomDamage(this), damage);
        double push = 1.0D - target.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).getAttributeValue();
        target.addVelocity(direction.x * 2.5D * push, direction.y * 0.5D * push, direction.z * 2.5D * push);
    }

    public static DamageSource sonicBoomDamage(EntityWarden warden) {
        return new EntityDamageSource("sonic_boom", warden).setDamageBypassesArmor().setDamageIsAbsolute().setMagicDamage();
    }

    public float getTendrilAnimation(float partialTick) {
        return (this.tendrilAnimationO + (this.tendrilAnimation - this.tendrilAnimationO) * partialTick) / 10.0F;
    }

    public float getHeartAnimation(float partialTick) {
        return (this.heartAnimationO + (this.heartAnimation - this.heartAnimationO) * partialTick) / 10.0F;
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        if (DATA_WARDEN_STATE.equals(key)) {
            byte state = this.getWardenState();
            this.particleTicks = 0;
            this.emergeAnimationState.stop();
            this.diggingAnimationState.stop();
            this.roarAnimationState.stop();
            this.sniffAnimationState.stop();
            switch (state) {
                case STATE_EMERGING:
                    this.emergeAnimationState.start(this.ticksExisted);
                    break;
                case STATE_DIGGING:
                    this.diggingAnimationState.start(this.ticksExisted);
                    break;
                case STATE_ROARING:
                    this.roarAnimationState.start(this.ticksExisted);
                    break;
                case STATE_SNIFFING:
                    this.sniffAnimationState.start(this.ticksExisted);
                    break;
            }
            this.applySize();
        }
        super.notifyDataManagerChange(key);
    }

    @Override
    public void handleStatusUpdate(byte entityId) {
        if (entityId == 4) {
            this.roarAnimationState.stop();
            this.attackAnimationState.start(this.ticksExisted);
        } else if (entityId == 61) {
            this.tendrilAnimation = 10;
        } else if (entityId == 62) {
            this.sonicBoomAnimationState.start(this.ticksExisted);
        } else {
            super.handleStatusUpdate(entityId);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        this.world.setEntityState(this, (byte) 4);
        this.playSound(ModSounds.WARDEN_ATTACK_IMPACT, 10.0F, this.getSoundPitch());
        this.sonicBoomCooldown = 40;
        boolean blocking = target instanceof EntityPlayer && ((EntityPlayer) target).isActiveItemStackBlocking();
        boolean hurt = super.attackEntityAsMob(target);
        if (hurt && target instanceof EntityLivingBase) {
            ((EntityLivingBase) target).knockBack(this, 0.75F, MathHelper.sin(this.rotationYaw * 0.017453292F), -MathHelper.cos(this.rotationYaw * 0.017453292F));
        }
        if (blocking) {
            ((EntityPlayer) target).disableShield(true);
        }
        return hurt;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("DigCooldown", this.digCooldown);
        NBTTagList suspects = new NBTTagList();
        for (Map.Entry<UUID, Integer> entry : this.angerMap.entrySet()) {
            NBTTagCompound s = new NBTTagCompound();
            s.setUniqueId("uuid", entry.getKey());
            s.setInteger("anger", entry.getValue());
            suspects.appendTag(s);
        }
        tag.setTag("anger", suspects);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("DigCooldown")) {
            this.digCooldown = tag.getInteger("DigCooldown");
        }
        this.angerMap.clear();
        NBTTagList suspects = tag.getTagList("anger", 10);
        for (int i = 0; i < suspects.tagCount(); i++) {
            NBTTagCompound s = suspects.getCompoundTagAt(i);
            if (s.hasUniqueId("uuid")) {
                this.angerMap.put(s.getUniqueId("uuid"), s.getInteger("anger"));
            }
        }
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier) {
        this.entityDropItem(new ItemStack(ModBlocks.SCULK_CATALYST), 0.0F);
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
        return ModSounds.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.WARDEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, Block block) {
        this.playSound(ModSounds.WARDEN_STEP, 10.0F, 1.0F);
    }

    private static class FlatNode extends PathPoint {
        FlatNode(int x, int y, int z) {
            super(x, y, z);
        }

        @Override
        public float distanceTo(PathPoint other) {
            float dx = other.x - this.x;
            float dz = other.z - this.z;
            return MathHelper.sqrt(dx * dx + dz * dz);
        }
    }

    private static class WardenCombatGoal extends EntityAIBase {
        private final EntityWarden warden;
        private int pathTicks;

        WardenCombatGoal(EntityWarden warden) {
            this.warden = warden;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.warden.getAttackTarget();
            return this.warden.getWardenState() == STATE_STANDING && target != null && target.isEntityAlive();
        }

        @Override
        public void startExecuting() {
            this.pathTicks = 0;
        }

        @Override
        public void resetTask() {
            this.warden.getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = this.warden.getAttackTarget();
            if (target == null) {
                return;
            }
            this.warden.getLookHelper().setLookPositionWithEntity(target, 45.0F, 90.0F);
            float width = this.warden.width * 2.0F;
            boolean inReach = this.warden.getDistanceSq(target) <= width * width + target.width
                    && this.warden.getEntitySenses().canSee(target);
            if (inReach) {
                this.warden.getNavigator().clearPath();
                if (this.warden.meleeCooldown <= 0) {
                    this.warden.swingArm(EnumHand.MAIN_HAND);
                    this.warden.attackEntityAsMob(target);
                    this.warden.meleeCooldown = 18;
                }
            } else if (--this.pathTicks <= 0) {
                this.pathTicks = 5;
                this.warden.getNavigator().tryMoveToEntityLiving(target, 1.2D);
            }
        }
    }

    /** Walks to the last disturbance, for five seconds at most. */
    private static class WardenInvestigateGoal extends EntityAIBase {
        private final EntityWarden warden;
        private int pathTicks;

        WardenInvestigateGoal(EntityWarden warden) {
            this.warden = warden;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return this.warden.getWardenState() == STATE_STANDING && this.warden.getAttackTarget() == null
                    && this.warden.disturbanceLocation != null;
        }

        @Override
        public void startExecuting() {
            this.pathTicks = 0;
        }

        @Override
        public void resetTask() {
            this.warden.getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            BlockPos pos = this.warden.disturbanceLocation;
            if (pos == null) {
                return;
            }
            this.warden.getLookHelper().setLookPosition(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 45.0F, 90.0F);
            if (this.warden.getDistanceSqToCenter(pos) < 4.0D) {
                this.warden.getNavigator().clearPath();
            } else if (--this.pathTicks <= 0) {
                this.pathTicks = 5;
                this.warden.getNavigator().tryMoveToXYZ(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.7D);
            }
        }
    }
}

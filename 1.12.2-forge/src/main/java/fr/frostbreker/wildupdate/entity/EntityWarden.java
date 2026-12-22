package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.block.BlockSculkShrieker;
import fr.frostbreker.wildupdate.block.TileEntitySculkSensor;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class EntityWarden extends EntityMob {
    private static final DataParameter<Integer> DATA_ANGER =
            EntityDataManager.createKey(EntityWarden.class, DataSerializers.VARINT);
    private static final DataParameter<Byte> DATA_STATE =
            EntityDataManager.createKey(EntityWarden.class, DataSerializers.BYTE);

    public static final byte STATE_STANDING = 0;
    public static final byte STATE_EMERGING = 1;
    public static final byte STATE_DIGGING = 2;
    public static final byte STATE_ROARING = 3;
    public static final byte STATE_SNIFFING = 4;

    private final Map<UUID, Integer> angerMap = new HashMap<>();
    private int digCooldown = 1200;
    private int stateTicks;
    private int sniffCooldown = 140;
    private int vibrationCooldown;
    private int meleeCooldown;
    private int sonicBoomCooldown = 200;
    private int sonicBoomActiveTicks;
    @Nullable
    private BlockPos disturbance;
    private int disturbanceTimer;
    @Nullable
    private EntityLivingBase roarTarget;

    public EntityWarden(World worldIn) {
        super(worldIn);
        this.setSize(0.9F, 2.9F);
        this.isImmuneToFire = true;
        this.experienceValue = 5;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(500.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3D);
        this.getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        this.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(30.0D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DATA_ANGER, 0);
        this.dataManager.register(DATA_STATE, STATE_STANDING);
    }

    public byte getWardenState() {
        return this.dataManager.get(DATA_STATE);
    }

    public void setWardenState(byte state) {
        this.dataManager.set(DATA_STATE, state);
    }

    public int getClientAnger() {
        return this.dataManager.get(DATA_ANGER);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new AIWardenCombat(this));
        this.tasks.addTask(2, new AIWardenInvestigate(this));
        this.tasks.addTask(3, new EntityAIWander(this, 0.5D));
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean isEntityInvulnerable(DamageSource source) {
        byte s = this.getWardenState();
        return ((s == STATE_EMERGING || s == STATE_DIGGING) && !source.canHarmInCreative()) || super.isEntityInvulnerable(source);
    }

    public boolean canTarget(@Nullable Entity e) {
        if (!(e instanceof EntityLivingBase)) return false;
        EntityLivingBase living = (EntityLivingBase) e;
        if (!living.isEntityAlive() || living instanceof EntityWarden || living instanceof EntityArmorStand) return false;
        if (living instanceof EntityPlayer) {
            EntityPlayer p = (EntityPlayer) living;
            if (p.capabilities.isCreativeMode || p.isSpectator()) return false;
        }
        return true;
    }

    public void increaseAnger(@Nullable Entity e, int amount, boolean sound) {
        if (e == null || !canTarget(e)) return;
        int next = Math.min(150, this.angerMap.getOrDefault(e.getUniqueID(), 0) + amount);
        this.angerMap.put(e.getUniqueID(), next);
        this.digCooldown = 1200;
        if (sound) {
            this.playSound(next >= 40 ? ModSounds.WARDEN_LISTENING_ANGRY : ModSounds.WARDEN_LISTENING, 10.0F, 1.0F);
        }
    }

    public void onVibrationHeard(BlockPos pos, @Nullable Entity source) {
        if (this.world.isRemote || this.isAIDisabled() || !this.isEntityAlive() || this.vibrationCooldown > 0) return;
        byte s = this.getWardenState();
        if (s == STATE_EMERGING || s == STATE_DIGGING) return;
        this.vibrationCooldown = 40;
        this.playSound(ModSounds.WARDEN_TENDRIL_CLICKS, 5.0F, 1.0F);
        if (source != null) this.increaseAnger(source, 35, true);
        this.disturbance = pos.toImmutable();
        this.disturbanceTimer = 100;
        this.digCooldown = 1200;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (!this.world.isRemote && hurt && source.getTrueSource() instanceof EntityLivingBase && canTarget(source.getTrueSource())) {
            EntityLivingBase attacker = (EntityLivingBase) source.getTrueSource();
            this.increaseAnger(attacker, 100, false);
            if (this.getAttackTarget() == null) {
                this.setAttackTarget(attacker);
                this.sonicBoomCooldown = 200;
            }
        }
        return hurt;
    }

    @Override
    protected void dropFewItems(boolean wasRecentlyHit, int lootingModifier) {
        if (wasRecentlyHit) {
            this.entityDropItem(new ItemStack(ModBlocks.SCULK_CATALYST), 0.0F);
        }
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.world.isRemote) {
            int delay = Math.max(10, 40 - (int) (MathHelper.clamp(this.getClientAnger() / 80.0F, 0.0F, 1.0F) * 30.0F));
            if (this.ticksExisted % delay == 0) {
                this.world.playSound(this.posX, this.posY, this.posZ, ModSounds.WARDEN_HEARTBEAT, this.getSoundCategory(), 5.0F, 1.0F, false);
            }
            return;
        }
        WorldServer sw = (WorldServer) this.world;
        if ((this.ticksExisted + this.getEntityId()) % 120 == 0) {
            BlockSculkShrieker.applyDarknessAround(sw, this.getPosition(), 20);
        }
        if (this.ticksExisted % 20 == 0) {
            int max = 0;
            Iterator<Map.Entry<UUID, Integer>> it = this.angerMap.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Integer> en = it.next();
                int v = en.getValue() - 1;
                if (v <= 0) it.remove();
                else {
                    en.setValue(v);
                    if (v > max) max = v;
                }
            }
            this.dataManager.set(DATA_ANGER, max);
        }
        if (this.vibrationCooldown > 0) this.vibrationCooldown--;
        if (this.meleeCooldown > 0) this.meleeCooldown--;
        if (this.sonicBoomCooldown > 0) this.sonicBoomCooldown--;
        if (this.disturbanceTimer > 0 && --this.disturbanceTimer == 0) this.disturbance = null;

        byte state = this.getWardenState();
        if (state == STATE_EMERGING) {
            this.getNavigator().clearPath();
            if (--this.stateTicks <= 0) this.setWardenState(STATE_STANDING);
            return;
        }
        if (state == STATE_DIGGING) {
            this.getNavigator().clearPath();
            if (--this.stateTicks <= 0) this.setDead();
            return;
        }
        if (state == STATE_ROARING) {
            this.getNavigator().clearPath();
            if (this.stateTicks == 59) this.playSound(ModSounds.WARDEN_ROAR, 3.0F, 1.0F);
            if (--this.stateTicks <= 0) {
                this.setWardenState(STATE_STANDING);
                if (this.roarTarget != null && canTarget(this.roarTarget)) {
                    this.setAttackTarget(this.roarTarget);
                    this.sonicBoomCooldown = 200;
                }
                this.roarTarget = null;
            }
            return;
        }
        if (state == STATE_SNIFFING) {
            this.getNavigator().clearPath();
            if (--this.stateTicks <= 0) {
                this.setWardenState(STATE_STANDING);
                List<EntityLivingBase> list = sw.getEntitiesWithinAABB(EntityLivingBase.class,
                        this.getEntityBoundingBox().grow(6.0D, 20.0D, 6.0D), this::canTarget);
                if (!list.isEmpty()) {
                    this.increaseAnger(list.get(0), 35, true);
                    this.disturbance = list.get(0).getPosition();
                    this.disturbanceTimer = 100;
                }
                this.sniffCooldown = 100 + this.rand.nextInt(100);
            }
            return;
        }

        // Check angry target
        if (this.getAttackTarget() == null) {
            EntityLivingBase best = null;
            int bestAnger = 79;
            for (Map.Entry<UUID, Integer> en : this.angerMap.entrySet()) {
                if (en.getValue() > bestAnger) {
                    Entity e = sw.getEntityFromUuid(en.getKey());
                    if (e instanceof EntityLivingBase && canTarget(e)) {
                        bestAnger = en.getValue();
                        best = (EntityLivingBase) e;
                    }
                }
            }
            if (best != null) {
                this.roarTarget = best;
                this.setWardenState(STATE_ROARING);
                this.stateTicks = 84;
                return;
            }
            if (this.sniffCooldown > 0) this.sniffCooldown--;
            else if (this.disturbance == null) {
                this.setWardenState(STATE_SNIFFING);
                this.stateTicks = 84;
                this.playSound(ModSounds.WARDEN_SNIFF, 5.0F, 1.0F);
                return;
            }
            if (!this.isNoDespawnRequired() && --this.digCooldown <= 0) {
                this.setWardenState(STATE_DIGGING);
                this.stateTicks = 100;
                this.playSound(ModSounds.WARDEN_DIG, 5.0F, 1.0F);
            }
        } else if (!canTarget(this.getAttackTarget())) {
            this.setAttackTarget(null);
        } else {
            this.digCooldown = 1200;
        }
    }

    public static boolean trySummonWarden(WorldServer world, BlockPos shriekerPos) {
        int[] dyOrder = {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5, 6, -6};
        for (int attempt = 0; attempt < 24; attempt++) {
            int x = shriekerPos.getX() + world.rand.nextInt(11) - 5;
            int z = shriekerPos.getZ() + world.rand.nextInt(11) - 5;
            for (int dy : dyOrder) {
                BlockPos pos = new BlockPos(x, shriekerPos.getY() + dy, z);
                if (world.getBlockState(pos.down()).isFullCube()
                        && world.isAirBlock(pos)
                        && world.isAirBlock(pos.up())
                        && world.isAirBlock(pos.up(2))) {
                    EntityWarden warden = new EntityWarden(world);
                    warden.setLocationAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
                    warden.setWardenState(STATE_EMERGING);
                    warden.stateTicks = 134;
                    warden.playSound(ModSounds.WARDEN_EMERGE, 5.0F, 1.0F);
                    world.spawnEntity(warden);
                    return true;
                }
            }
        }
        return false;
    }

    public static void notifyNearbyWardens(WorldServer world, BlockPos pos, @Nullable Entity source) {
        if (source instanceof EntityWarden) {
            return;
        }
        for (EntityWarden w : world.getEntitiesWithinAABB(EntityWarden.class, new AxisAlignedBB(pos).grow(16.0D))) {
            if (w != source && !TileEntitySculkSensor.isOccludedByWool(world, pos, w.getPosition())) {
                w.onVibrationHeard(pos, source);
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("DigCooldown", this.digCooldown);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        if (compound.hasKey("DigCooldown")) this.digCooldown = compound.getInteger("DigCooldown");
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.getClientAnger() >= 80 ? ModSounds.WARDEN_ANGRY
                : this.getClientAnger() >= 40 ? ModSounds.WARDEN_AGITATED
                : ModSounds.WARDEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return ModSounds.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.WARDEN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, Block blockIn) {
        this.playSound(ModSounds.WARDEN_STEP, 10.0F, 1.0F);
    }

    private static class AIWardenCombat extends EntityAIBase {
        private final EntityWarden warden;

        AIWardenCombat(EntityWarden warden) {
            this.warden = warden;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return warden.getWardenState() == STATE_STANDING && warden.getAttackTarget() != null && warden.getAttackTarget().isEntityAlive();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = warden.getAttackTarget();
            if (target == null) return;
            warden.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);

            if (warden.sonicBoomActiveTicks > 0) {
                warden.getNavigator().clearPath();
                warden.sonicBoomActiveTicks--;
                if (warden.sonicBoomActiveTicks == 26) {
                    fireSonicBoom(target);
                }
                if (warden.sonicBoomActiveTicks == 0) warden.sonicBoomCooldown = 40;
                return;
            }

            if (warden.getDistanceSq(target) <= 9.0D && warden.meleeCooldown <= 0) {
                warden.attackEntityAsMob(target);
                warden.playSound(ModSounds.WARDEN_ATTACK_IMPACT, 10.0F, 1.0F);
                warden.meleeCooldown = 18;
                warden.sonicBoomCooldown = 40;
            } else {
                warden.getNavigator().tryMoveToEntityLiving(target, 1.2D);
                double dx = target.posX - warden.posX;
                double dz = target.posZ - warden.posZ;
                if (warden.sonicBoomCooldown <= 0 && dx * dx + dz * dz <= 225.0D && Math.abs(target.posY - warden.posY) <= 20.0D) {
                    warden.sonicBoomActiveTicks = 60;
                    warden.meleeCooldown = 60;
                    warden.playSound(ModSounds.WARDEN_SONIC_CHARGE, 3.0F, 1.0F);
                }
            }
        }

        private void fireSonicBoom(EntityLivingBase target) {
            if (!(warden.world instanceof WorldServer)) return;
            WorldServer sw = (WorldServer) warden.world;
            Vec3d origin = new Vec3d(warden.posX, warden.posY + 1.6D, warden.posZ);
            Vec3d dest = new Vec3d(target.posX, target.posY + target.getEyeHeight(), target.posZ);
            Vec3d diff = dest.subtract(origin);
            Vec3d dir = diff.normalize();
            int steps = MathHelper.floor(diff.length()) + 7;
            for (int i = 1; i < steps; i++) {
                Vec3d p = origin.add(dir.scale(i));
                sw.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, p.x, p.y, p.z, 1, 0.0D, 0.0D, 0.0D, 0.0D, new int[0]);
            }
            warden.playSound(ModSounds.WARDEN_SONIC_BOOM, 3.0F, 1.0F);
            DamageSource dmg = new EntityDamageSource("sonic_boom", warden).setDamageBypassesArmor().setMagicDamage();
            target.attackEntityFrom(dmg, 10.0F);
            target.addVelocity(dir.x * 2.5D, dir.y * 0.5D + 0.3D, dir.z * 2.5D);
        }
    }

    private static class AIWardenInvestigate extends EntityAIBase {
        private final EntityWarden warden;

        AIWardenInvestigate(EntityWarden warden) {
            this.warden = warden;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return warden.getWardenState() == STATE_STANDING && warden.getAttackTarget() == null && warden.disturbance != null;
        }

        @Override
        public void updateTask() {
            if (warden.disturbance != null && warden.getDistanceSq(warden.disturbance) > 4.0D) {
                warden.getNavigator().tryMoveToXYZ(warden.disturbance.getX() + 0.5D, warden.disturbance.getY(), warden.disturbance.getZ() + 0.5D, 0.7D);
            }
        }
    }
}

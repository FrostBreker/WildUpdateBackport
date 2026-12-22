package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

public class EntityFrog extends EntityAnimal {
    public static final int VARIANT_TEMPERATE = 0;
    public static final int VARIANT_WARM = 1;
    public static final int VARIANT_COLD = 2;

    private static final DataParameter<Integer> DATA_VARIANT =
            EntityDataManager.createKey(EntityFrog.class, DataSerializers.VARINT);
    private static final DataParameter<Byte> DATA_STATE =
            EntityDataManager.createKey(EntityFrog.class, DataSerializers.BYTE);

    public static final byte STATE_IDLE = 0;
    public static final byte STATE_CROAKING = 1;
    public static final byte STATE_TONGUE = 2;
    public static final byte STATE_JUMP = 3;

    public final AnimationState jumpAnimationState = new AnimationState();
    public final AnimationState croakAnimationState = new AnimationState();
    public final AnimationState tongueAnimationState = new AnimationState();
    public final AnimationState walkAnimationState = new AnimationState();

    private boolean pregnant = false;
    private int croakCooldown = 80;
    private int jumpCooldown = 100;

    public EntityFrog(World worldIn) {
        super(worldIn);
        this.setSize(0.5F, 0.5F);
        this.stepHeight = 1.0F;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(10.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.25D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DATA_VARIANT, VARIANT_TEMPERATE);
        this.dataManager.register(DATA_STATE, STATE_IDLE);
    }

    public int getVariant() {
        return this.dataManager.get(DATA_VARIANT);
    }

    public void setVariant(int variant) {
        this.dataManager.set(DATA_VARIANT, variant);
    }

    public byte getActionState() {
        return this.dataManager.get(DATA_STATE);
    }

    public void setActionState(byte state) {
        this.dataManager.set(DATA_STATE, state);
    }

    public ResourceLocation getTexture() {
        switch (this.getVariant()) {
            case VARIANT_WARM: return WildUpdateMod.id("textures/entity/frog/warm_frog.png");
            case VARIANT_COLD: return WildUpdateMod.id("textures/entity/frog/cold_frog.png");
            default: return WildUpdateMod.id("textures/entity/frog/temperate_frog.png");
        }
    }

    public static int variantFromBiome(Biome biome) {
        if (biome == null) return VARIANT_TEMPERATE;
        if (biome.getRegistryName() != null && "mangrove_swamp".equals(biome.getRegistryName().getPath())) {
            return VARIANT_WARM;
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.COLD)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.END)) {
            return VARIANT_COLD;
        }
        if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.HOT)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.JUNGLE)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.SAVANNA)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.MESA)
                || BiomeDictionary.hasType(biome, BiomeDictionary.Type.NETHER)) {
            return VARIANT_WARM;
        }
        return VARIANT_TEMPERATE;
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIPanic(this, 1.8D));
        this.tasks.addTask(2, new AILaySpawn(this));
        this.tasks.addTask(3, new AITongueAttack(this));
        this.tasks.addTask(4, new EntityAIMate(this, 1.0D));
        this.tasks.addTask(5, new EntityAITempt(this, 1.25D, Items.SLIME_BALL, false));
        this.tasks.addTask(6, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(8, new EntityAILookIdle(this));
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.getItem() == Items.SLIME_BALL;
    }

    @Nullable
    @Override
    public EntityAgeable createChild(EntityAgeable ageable) {
        this.pregnant = true;
        return null;
    }

    @Nullable
    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData livingdata) {
        this.setVariant(variantFromBiome(this.world.getBiome(this.getPosition())));
        return super.onInitialSpawn(difficulty, livingdata);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.world.isRemote) {
            byte s = this.getActionState();
            if (s == STATE_CROAKING) this.croakAnimationState.startIfStopped(this.ticksExisted);
            else this.croakAnimationState.stop();
            if (s == STATE_TONGUE) this.tongueAnimationState.startIfStopped(this.ticksExisted);
            else this.tongueAnimationState.stop();
            if (s == STATE_JUMP) this.jumpAnimationState.startIfStopped(this.ticksExisted);
            else this.jumpAnimationState.stop();
            boolean moving = this.motionX * this.motionX + this.motionZ * this.motionZ > 1.0E-5D;
            if (moving && this.onGround && s == STATE_IDLE) this.walkAnimationState.startIfStopped(this.ticksExisted);
            else this.walkAnimationState.stop();
        } else {
            if (croakCooldown > 0) croakCooldown--;
            if (jumpCooldown > 0) jumpCooldown--;
            if (this.getActionState() == STATE_JUMP && (this.onGround || this.isInWater())) {
                this.setActionState(STATE_IDLE);
            }
            if (croakCooldown <= 0 && this.onGround && !this.isInWater() && this.getActionState() == STATE_IDLE && this.rand.nextInt(80) == 0) {
                this.setActionState(STATE_CROAKING);
                this.croakCooldown = 140;
            } else if (this.getActionState() == STATE_CROAKING && this.croakCooldown < 80) {
                this.setActionState(STATE_IDLE);
            }
        }
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
        super.fall(Math.max(0.0F, distance - 5.0F), damageMultiplier);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("Variant", this.getVariant());
        compound.setBoolean("IsPregnant", this.pregnant);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.setVariant(compound.getInteger("Variant"));
        this.pregnant = compound.getBoolean("IsPregnant");
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.FROG_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return ModSounds.FROG_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.FROG_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, Block blockIn) {
        this.playSound(ModSounds.FROG_STEP, 0.15F, 1.0F);
    }

    private static class AILaySpawn extends EntityAIBase {
        private final EntityFrog frog;
        private BlockPos targetWater;

        AILaySpawn(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!frog.pregnant) return false;
            BlockPos o = frog.getPosition();
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        BlockPos p = o.add(dx, dy, dz);
                        if (frog.world.getBlockState(p).getMaterial() == Material.WATER && frog.world.isAirBlock(p.up())) {
                            targetWater = p;
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        @Override
        public void updateTask() {
            if (targetWater == null) return;
            if (frog.getDistanceSq(targetWater) <= 4.0D) {
                frog.world.setBlockState(targetWater.up(), ModBlocks.FROGSPAWN.getDefaultState(), 3);
                frog.world.playSound(null, frog.getPosition(), ModSounds.FROG_LAY_SPAWN, SoundCategory.BLOCKS, 1.0F, 1.0F);
                frog.pregnant = false;
                targetWater = null;
            } else {
                frog.getNavigator().tryMoveToXYZ(targetWater.getX() + 0.5D, targetWater.getY() + 1.0D, targetWater.getZ() + 0.5D, 1.0D);
            }
        }
    }

    private static class AITongueAttack extends EntityAIBase {
        private final EntityFrog frog;
        private EntityLivingBase target;
        private int timer;

        AITongueAttack(EntityFrog frog) {
            this.frog = frog;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (frog.isInLove()) return false;
            List<EntitySlime> slimes = frog.world.getEntitiesWithinAABB(EntitySlime.class,
                    frog.getEntityBoundingBox().grow(8.0D),
                    e -> e.isEntityAlive() && e.getSlimeSize() == 1 && frog.canEntityBeSeen(e));
            slimes.sort(Comparator.comparingDouble(frog::getDistanceSq));
            if (!slimes.isEmpty()) {
                this.target = slimes.get(0);
                return true;
            }
            return false;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return target != null && target.isEntityAlive() && timer < 60;
        }

        @Override
        public void startExecuting() {
            timer = 0;
        }

        @Override
        public void updateTask() {
            timer++;
            if (target == null) return;
            frog.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
            if (frog.getDistance(target) < 2.0F) {
                frog.setActionState(STATE_TONGUE);
                frog.playSound(ModSounds.FROG_TONGUE, 2.0F, 1.0F);
                frog.playSound(ModSounds.FROG_EAT, 2.0F, 1.0F);
                target.attackEntityFrom(DamageSource.causeMobDamage(frog), 10.0F);
                timer = 60;
            } else {
                frog.getNavigator().tryMoveToEntityLiving(target, 1.5D);
            }
        }

        @Override
        public void resetTask() {
            frog.setActionState(STATE_IDLE);
            target = null;
        }
    }
}

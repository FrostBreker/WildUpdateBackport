package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.entity.ai.FollowFoodGoal;
import fr.frostbreker.wildupdate.entity.ai.SmoothSwimmingMoveHelper;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.init.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateSwimmer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** The tadpole of 1.19: a small fish that becomes a frog after one day. */
public class EntityTadpole extends EntityCreature {
    public static final int TICKS_TO_BE_FROG = 24000;
    private static final int TOTAL_AIR = 300;

    private int age;
    private boolean fromBucket;

    public EntityTadpole(World world) {
        super(world);
        this.setSize(0.4F, 0.3F);
        this.moveHelper = new SmoothSwimmingMoveHelper(this);
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        return new PathNavigateSwimmer(this, world);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(6.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(1.0D);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAIPanic(this, 2.0D));
        this.tasks.addTask(1, new FollowFoodGoal(this, 1.25D, Items.SLIME_BALL));
        this.tasks.addTask(2, new EntityAIWander(this, 0.5D, 14) {
            @Nullable
            @Override
            protected Vec3d getPosition() {
                return EntityTadpole.this.findWater();
            }
        });
    }

    @Nullable
    private Vec3d findWater() {
        BlockPos here = new BlockPos(this);
        for (int i = 0; i < 10; i++) {
            BlockPos pos = here.add(this.rand.nextInt(21) - 10, this.rand.nextInt(15) - 7, this.rand.nextInt(21) - 10);
            if (this.world.isBlockLoaded(pos) && this.world.getBlockState(pos).getMaterial() == Material.WATER) {
                return new Vec3d(pos);
            }
        }
        return null;
    }

    @Override
    public float getEyeHeight() {
        return this.height * 0.65F;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    protected boolean canDespawn() {
        return !this.fromBucket && !this.hasCustomName();
    }

    /** The game fills the air of whoever is out of the water: a tadpole loses it there. */
    @Override
    public void onEntityUpdate() {
        int air = this.getAir();
        super.onEntityUpdate();
        if (this.isEntityAlive() && !this.isInWater()) {
            this.setAir(air - 1);
            if (this.getAir() == -20) {
                this.setAir(0);
                this.attackEntityFrom(DamageSource.DROWN, 2.0F);
            }
        } else {
            this.setAir(TOTAL_AIR);
        }
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (this.isServerWorld() && this.isInWater()) {
            this.moveRelative(strafe, vertical, forward, 0.01F);
            this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.9D;
            this.motionY = this.motionY * 0.9D - 0.005D;
            this.motionZ *= 0.9D;
        } else {
            super.travel(strafe, vertical, forward);
        }
    }

    @Override
    public void onLivingUpdate() {
        if (!this.isInWater() && this.onGround && this.collidedVertically) {
            this.motionX += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05F;
            this.motionY += 0.4D;
            this.motionZ += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05F;
            this.onGround = false;
            this.isAirBorne = true;
            this.playSound(ModSounds.TADPOLE_FLOP, this.getSoundVolume(), this.getSoundPitch());
        }
        super.onLivingUpdate();
        if (!this.world.isRemote) {
            this.setAge(this.age + 1);
        }
    }

    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.getItem() == Items.WATER_BUCKET && this.isEntityAlive()) {
            this.playSound(ModSounds.BUCKET_FILL_TADPOLE, 1.0F, 1.0F);
            if (!this.world.isRemote) {
                ItemStack bucket = this.toBucket();
                // Like vanilla, a creative player keeps the water bucket and gets one tadpole bucket.
                if (player.capabilities.isCreativeMode) {
                    if (!player.inventory.hasItemStack(bucket)) {
                        player.inventory.addItemStackToInventory(bucket);
                    }
                } else {
                    stack.shrink(1);
                    if (stack.isEmpty()) {
                        player.setHeldItem(hand, bucket);
                    } else if (!player.inventory.addItemStackToInventory(bucket)) {
                        player.dropItem(bucket, false);
                    }
                }
                this.setDead();
            }
            return true;
        }
        if (stack.getItem() == Items.SLIME_BALL) {
            if (!player.capabilities.isCreativeMode) {
                stack.shrink(1);
            }
            int seconds = (int) (Math.max(0, TICKS_TO_BE_FROG - this.age) / 20.0F * 0.1F);
            this.setAge(this.age + seconds * 20);
            this.world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, this.posX + (this.rand.nextDouble() - 0.5D) * this.width * 2.0D,
                    this.posY + this.rand.nextDouble() * this.height + 0.5D, this.posZ + (this.rand.nextDouble() - 0.5D) * this.width * 2.0D, 0.0D, 0.0D, 0.0D);
            return true;
        }
        return super.processInteract(player, hand);
    }

    private ItemStack toBucket() {
        ItemStack bucket = new ItemStack(ModItems.TADPOLE_BUCKET);
        if (this.hasCustomName()) {
            bucket.setStackDisplayName(this.getCustomNameTag());
        }
        NBTTagCompound tag = bucket.hasTagCompound() ? bucket.getTagCompound() : new NBTTagCompound();
        if (this.isAIDisabled()) tag.setBoolean("NoAI", true);
        if (this.isSilent()) tag.setBoolean("Silent", true);
        if (this.hasNoGravity()) tag.setBoolean("NoGravity", true);
        if (this.isGlowing()) tag.setBoolean("Glowing", true);
        if (this.getIsInvulnerable()) tag.setBoolean("Invulnerable", true);
        tag.setFloat("Health", this.getHealth());
        tag.setInteger("Age", this.age);
        bucket.setTagCompound(tag);
        return bucket;
    }

    /** The bucket gives back what {@link #toBucket()} put into it. */
    public void loadFromBucket(ItemStack bucket) {
        this.fromBucket = true;
        if (bucket.hasDisplayName()) {
            this.setCustomNameTag(bucket.getDisplayName());
        }
        NBTTagCompound tag = bucket.getTagCompound();
        if (tag == null) {
            return;
        }
        this.setNoAI(tag.getBoolean("NoAI"));
        this.setSilent(tag.getBoolean("Silent"));
        this.setNoGravity(tag.getBoolean("NoGravity"));
        this.setGlowing(tag.getBoolean("Glowing"));
        this.setEntityInvulnerable(tag.getBoolean("Invulnerable"));
        if (tag.hasKey("Health", 99)) this.setHealth(tag.getFloat("Health"));
        this.age = tag.getInteger("Age");
    }

    public int getAge() {
        return this.age;
    }

    public void setAge(int age) {
        this.age = age;
        if (age >= TICKS_TO_BE_FROG && !this.world.isRemote && !this.isDead) {
            this.growUp();
        }
    }

    private void growUp() {
        EntityFrog frog = new EntityFrog(this.world);
        frog.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, this.rotationPitch);
        frog.onInitialSpawn(this.world.getDifficultyForLocation(new BlockPos(frog)), null);
        frog.setNoAI(this.isAIDisabled());
        if (this.hasCustomName()) {
            frog.setCustomNameTag(this.getCustomNameTag());
            frog.setAlwaysRenderNameTag(this.getAlwaysRenderNameTag());
        }
        frog.enablePersistence();
        this.playSound(ModSounds.TADPOLE_GROW_UP, 0.15F, 1.0F);
        this.world.spawnEntity(frog);
        this.setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("Age", this.age);
        tag.setBoolean("FromBucket", this.fromBucket);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.age = tag.getInteger("Age");
        this.fromBucket = tag.getBoolean("FromBucket");
    }

    /** No experience and no items. */
    @Override
    protected boolean canDropLoot() {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TADPOLE_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TADPOLE_DEATH;
    }
}

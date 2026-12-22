package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class EntityTadpole extends EntityWaterMob {
    public static final int TICKS_TO_BE_FROG = 24000;
    private int age;

    public EntityTadpole(World worldIn) {
        super(worldIn);
        this.setSize(0.4F, 0.3F);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(6.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3D);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote) {
            this.setAge(this.age + 1);
            if (this.isInWater() && this.rand.nextInt(40) == 0) {
                this.motionX = (this.rand.nextDouble() - 0.5D) * 0.2D;
                this.motionY = (this.rand.nextDouble() - 0.5D) * 0.1D;
                this.motionZ = (this.rand.nextDouble() - 0.5D) * 0.2D;
            }
        }
    }

    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.getItem() == Items.WATER_BUCKET) {
            if (!this.world.isRemote) {
                ItemStack bucket = new ItemStack(ModItems.TADPOLE_BUCKET);
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("Age", this.age);
                bucket.setTagCompound(tag);
                if (this.hasCustomName()) bucket.setStackDisplayName(this.getCustomNameTag());
                if (!player.capabilities.isCreativeMode) {
                    stack.shrink(1);
                    if (stack.isEmpty()) player.setHeldItem(hand, bucket);
                    else if (!player.inventory.addItemStackToInventory(bucket)) player.dropItem(bucket, false);
                }
                this.playSound(ModSounds.BUCKET_FILL_TADPOLE, 1.0F, 1.0F);
                this.setDead();
            }
            return true;
        }
        if (stack.getItem() == Items.SLIME_BALL) {
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            int rem = Math.max(0, TICKS_TO_BE_FROG - this.age);
            this.setAge(this.age + (int) (rem * 0.1F));
            this.world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, this.posX, this.posY + 0.3D, this.posZ, 0, 0, 0);
            return true;
        }
        return super.processInteract(player, hand);
    }

    public int getAge() {
        return this.age;
    }

    public void setAge(int newAge) {
        this.age = newAge;
        if (this.age >= TICKS_TO_BE_FROG && !this.world.isRemote) {
            EntityFrog frog = new EntityFrog(this.world);
            frog.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, this.rotationPitch);
            frog.setVariant(EntityFrog.variantFromBiome(this.world.getBiome(this.getPosition())));
            if (this.hasCustomName()) frog.setCustomNameTag(this.getCustomNameTag());
            frog.enablePersistence();
            this.playSound(ModSounds.TADPOLE_GROW_UP, 0.15F, 1.0F);
            this.world.spawnEntity(frog);
            this.setDead();
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("Age", this.age);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.age = compound.getInteger("Age");
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return ModSounds.TADPOLE_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TADPOLE_DEATH;
    }
}

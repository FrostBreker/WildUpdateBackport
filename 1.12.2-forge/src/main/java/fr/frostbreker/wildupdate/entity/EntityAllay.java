package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class EntityAllay extends EntityCreature {
    private static final DataParameter<Boolean> DATA_DANCING =
            EntityDataManager.createKey(EntityAllay.class, DataSerializers.BOOLEAN);
    private static final ResourceLocation AMETHYST_SHARD_ID = new ResourceLocation("cavesandcliffs", "amethyst_shard");

    private final InventoryBasic inventory = new InventoryBasic("Allay", false, 1);
    @Nullable
    private UUID likedPlayer;
    @Nullable
    private BlockPos likedNoteblock;
    private int noteblockCooldown;
    private int pickupCooldown;
    private int duplicationCooldown;
    @Nullable
    private BlockPos jukeboxPos;

    public EntityAllay(World worldIn) {
        super(worldIn);
        this.setSize(0.35F, 0.6F);
        this.setNoGravity(true);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.25D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DATA_DANCING, false);
    }

    public boolean isDancing() {
        return this.dataManager.get(DATA_DANCING);
    }

    public void setDancing(boolean dancing) {
        this.dataManager.set(DATA_DANCING, dancing);
    }

    public void setJukeboxPlaying(BlockPos pos, boolean playing) {
        if (playing) {
            this.jukeboxPos = pos.toImmutable();
            this.setDancing(true);
        } else if (this.jukeboxPos == null || this.jukeboxPos.equals(pos)) {
            this.jukeboxPos = null;
            this.setDancing(false);
        }
    }

    public void hearNoteblock(BlockPos pos) {
        this.likedNoteblock = pos.toImmutable();
        this.noteblockCooldown = 600;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (!this.world.isRemote) {
            if (this.ticksExisted % 10 == 0 && this.isEntityAlive()) this.heal(1.0F);
            if (this.noteblockCooldown > 0 && --this.noteblockCooldown == 0) this.likedNoteblock = null;
            if (this.pickupCooldown > 0) this.pickupCooldown--;
            if (this.duplicationCooldown > 0) this.duplicationCooldown--;
            if (this.isDancing() && this.ticksExisted % 20 == 0) {
                if (this.jukeboxPos == null || this.getDistanceSq(this.jukeboxPos) > 100.0D
                        || this.world.getBlockState(this.jukeboxPos).getBlock() != Blocks.JUKEBOX) {
                    this.setDancing(false);
                    this.jukeboxPos = null;
                }
            }
            tickAllayAI();
        }
    }

    private void tickAllayAI() {
        ItemStack held = this.getHeldItemMainhand();
        ItemStack inv = this.inventory.getStackInSlot(0);
        if (!inv.isEmpty()) {
            Vec3d target = getDepositPos();
            if (target != null) {
                flyToward(target, 0.25D);
                if (this.getPositionVector().distanceTo(target) < 2.5D) {
                    ItemStack drop = this.inventory.decrStackSize(0, 1);
                    EntityItem item = new EntityItem(this.world, this.posX, this.posY + 0.3D, this.posZ, drop);
                    this.world.spawnEntity(item);
                    this.pickupCooldown = 60;
                    this.playSound(ModSounds.ALLAY_ITEM_THROWN, 1.0F, 1.0F);
                }
            }
            return;
        }
        if (!held.isEmpty() && this.pickupCooldown <= 0) {
            List<EntityItem> items = this.world.getEntitiesWithinAABB(EntityItem.class,
                    this.getEntityBoundingBox().grow(24.0D),
                    e -> !e.isDead && !e.cannotPickup() && ItemStack.areItemsEqualIgnoreDurability(held, e.getItem()));
            items.sort(Comparator.comparingDouble(this::getDistanceSq));
            if (!items.isEmpty()) {
                EntityItem targetItem = items.get(0);
                flyToward(targetItem.getPositionVector(), 0.22D);
                if (this.getDistanceSq(targetItem) < 2.25D) {
                    ItemStack remain = this.inventory.addItem(targetItem.getItem());
                    if (remain.isEmpty()) targetItem.setDead();
                    else targetItem.setItem(remain);
                }
                return;
            }
        }
        Vec3d follow = getDepositPos();
        if (follow != null && this.getPositionVector().distanceTo(follow) > 4.0D && this.getPositionVector().distanceTo(follow) < 16.0D) {
            flyToward(follow, 0.2D);
        } else {
            this.motionX *= 0.85D;
            this.motionY *= 0.85D;
            this.motionZ *= 0.85D;
        }
    }

    private void flyToward(Vec3d target, double speed) {
        Vec3d diff = target.subtract(this.posX, this.posY + 0.3D, this.posZ);
        double len = diff.length();
        if (len > 0.05D) {
            this.motionX = diff.x / len * speed;
            this.motionY = diff.y / len * speed;
            this.motionZ = diff.z / len * speed;
            this.rotationYaw = (float) (Math.atan2(diff.z, diff.x) * (180.0D / Math.PI)) - 90.0F;
        }
    }

    @Nullable
    private Vec3d getDepositPos() {
        if (this.likedNoteblock != null && this.noteblockCooldown > 0
                && this.world.getBlockState(this.likedNoteblock).getBlock() == Blocks.NOTEBLOCK) {
            return new Vec3d(this.likedNoteblock.getX() + 0.5D, this.likedNoteblock.getY() + 1.5D, this.likedNoteblock.getZ() + 0.5D);
        }
        if (this.likedPlayer != null) {
            EntityPlayer p = this.world.getPlayerEntityByUUID(this.likedPlayer);
            if (p != null && p.isEntityAlive()) {
                return new Vec3d(p.posX, p.posY + p.getEyeHeight(), p.posZ);
            }
        }
        return null;
    }

    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack playerStack = player.getHeldItem(hand);
        ItemStack held = this.getHeldItemMainhand();
        Item amethyst = ForgeRegistries.ITEMS.getValue(AMETHYST_SHARD_ID);

        if (this.isDancing() && amethyst != null && playerStack.getItem() == amethyst && this.duplicationCooldown <= 0) {
            if (!this.world.isRemote) {
                EntityAllay copy = new EntityAllay(this.world);
                copy.setPosition(this.posX, this.posY, this.posZ);
                copy.duplicationCooldown = 6000;
                this.duplicationCooldown = 6000;
                this.world.spawnEntity(copy);
                this.world.playSound(null, this.getPosition(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.NEUTRAL, 1.5F, 1.0F);
                if (!player.capabilities.isCreativeMode) playerStack.shrink(1);
            } else {
                this.world.spawnParticle(EnumParticleTypes.HEART, this.posX, this.posY + 0.5D, this.posZ, 0, 0, 0);
            }
            return true;
        }

        if (held.isEmpty() && !playerStack.isEmpty()) {
            if (!this.world.isRemote) {
                ItemStack copy = playerStack.copy();
                copy.setCount(1);
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, copy);
                if (!player.capabilities.isCreativeMode) playerStack.shrink(1);
                this.likedPlayer = player.getUniqueID();
                this.playSound(ModSounds.ALLAY_ITEM_GIVEN, 2.0F, 1.0F);
            }
            return true;
        }

        if (!held.isEmpty() && hand == EnumHand.MAIN_HAND && playerStack.isEmpty()) {
            if (!this.world.isRemote) {
                this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
                player.setHeldItem(hand, held);
                ItemStack inv = this.inventory.removeStackFromSlot(0);
                if (!inv.isEmpty()) this.entityDropItem(inv, 0.2F);
                this.likedPlayer = null;
                this.playSound(ModSounds.ALLAY_ITEM_TAKEN, 2.0F, 1.0F);
            }
            return true;
        }
        return super.processInteract(player, hand);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("DuplicationCooldown", this.duplicationCooldown);
        if (this.likedPlayer != null) compound.setUniqueId("LikedPlayer", this.likedPlayer);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.duplicationCooldown = compound.getInteger("DuplicationCooldown");
        if (compound.hasUniqueId("LikedPlayer")) this.likedPlayer = compound.getUniqueId("LikedPlayer");
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.getHeldItemMainhand().isEmpty() ? ModSounds.ALLAY_AMBIENT_WITHOUT_ITEM : ModSounds.ALLAY_AMBIENT_WITH_ITEM;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return ModSounds.ALLAY_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ALLAY_DEATH;
    }
}

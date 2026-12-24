package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.advancement.WildAdvancements;
import fr.frostbreker.wildupdate.init.ModSounds;
import java.util.Comparator;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityFlyHelper;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateFlying;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class EntityAllay extends EntityCreature {
    private static final DataParameter<Boolean> DATA_DANCING = EntityDataManager.createKey(EntityAllay.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> DATA_CAN_DUPLICATE = EntityDataManager.createKey(EntityAllay.class, DataSerializers.BOOLEAN);

    private static final ResourceLocation AMETHYST_SHARD = new ResourceLocation("cavesandcliffs", "amethyst_shard");
    private static final ResourceLocation AMETHYST_CHIME = new ResourceLocation("cavesandcliffs", "block.amethyst_block.chime");
    private static final byte EVENT_DUPLICATE = 18;
    private static final int DUPLICATION_COOLDOWN = 6000;
    private static final int NOTEBLOCK_MEMORY = 600;
    private static final int PICKUP_COOLDOWN_AFTER_THROW = 60;
    private static final float[] THROW_PITCHES = {0.5625F, 0.625F, 0.75F, 0.9375F, 1.0F, 1.0F, 1.125F, 1.25F, 1.5F, 1.875F, 2.0F, 2.25F, 2.5F, 3.0F, 3.75F, 4.0F};

    private final InventoryBasic inventory = new InventoryBasic("Allay", false, 1);
    @Nullable
    private UUID likedPlayer;
    @Nullable
    private BlockPos likedNoteblock;
    private int noteblockMemory;
    private int pickupCooldown;
    private int duplicationCooldown;
    @Nullable
    private BlockPos jukebox;

    private float holdingTicks;
    private float lastHoldingTicks;
    private float dancingTicks;
    private float spinningTicks;
    private float lastSpinningTicks;

    public EntityAllay(World world) {
        super(world);
        this.setSize(0.35F, 0.6F);
        this.moveHelper = new EntityFlyHelper(this) {
            /** An allay hovers when it has nowhere to go. */
            @Override
            public void onUpdateMoveHelper() {
                super.onUpdateMoveHelper();
                EntityAllay.this.setNoGravity(true);
            }
        };
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.FLYING_SPEED).setBaseValue(0.1D);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(2.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20.0D);
        this.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.1D);
        this.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(48.0D);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DATA_DANCING, false);
        this.dataManager.register(DATA_CAN_DUPLICATE, true);
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        PathNavigateFlying navigator = new PathNavigateFlying(this, world);
        navigator.setCanOpenDoors(false);
        navigator.setCanFloat(true);
        navigator.setCanEnterDoors(true);
        return navigator;
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAISwimming(this));
        this.tasks.addTask(1, new EntityAIPanic(this, 2.5D));
        this.tasks.addTask(2, new CollectGoal(this));
        this.tasks.addTask(3, new DeliverGoal(this));
        this.tasks.addTask(4, new FollowGoal(this));
        this.tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(6, new EntityAIWander(this, 1.0D, 40) {
            @Nullable
            @Override
            protected Vec3d getPosition() {
                return EntityAllay.this.findAir();
            }
        });
    }

    /** A free place around, not far above the ground. */
    @Nullable
    private Vec3d findAir() {
        BlockPos here = new BlockPos(this);
        for (int i = 0; i < 10; i++) {
            BlockPos pos = here.add(this.rand.nextInt(17) - 8, this.rand.nextInt(9) - 4, this.rand.nextInt(17) - 8);
            if (!this.world.isBlockLoaded(pos) || !this.world.isAirBlock(pos)) {
                continue;
            }
            for (int drop = 1; drop <= 4; drop++) {
                if (!this.world.isAirBlock(pos.down(drop))) {
                    return new Vec3d(pos).add(0.5D, 0.0D, 0.5D);
                }
            }
        }
        return null;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public float getEyeHeight() {
        return this.height * 0.6F;
    }

    /** The player who gave the item cannot hurt the allay. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity attacker = source.getTrueSource();
        return !(attacker instanceof EntityPlayer && attacker.getUniqueID().equals(this.likedPlayer)) && super.attackEntityFrom(source, amount);
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.block.Block block) {
    }

    @Override
    public void fall(float distance, float multiplier) {
    }

    @Override
    protected void updateFallState(double y, boolean onGround, net.minecraft.block.state.IBlockState state, BlockPos pos) {
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (this.isServerWorld() || this.canPassengerSteer()) {
            boolean inLiquid = this.isInWater() || this.isInLava();
            double drag = this.isInWater() ? 0.8D : this.isInLava() ? 0.5D : 0.91D;
            this.moveRelative(strafe, vertical, forward, inLiquid ? 0.02F : this.getAIMoveSpeed());
            this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= drag;
            this.motionY *= drag;
            this.motionZ *= drag;
        }
        this.prevLimbSwingAmount = this.limbSwingAmount;
        double dx = this.posX - this.prevPosX;
        double dz = this.posZ - this.prevPosZ;
        this.limbSwingAmount += (Math.min(1.0F, MathHelper.sqrt(dx * dx + dz * dz) * 4.0F) - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (this.world.isRemote || !this.isEntityAlive()) {
            return;
        }
        if (this.ticksExisted % 10 == 0) this.heal(1.0F);
        if (this.noteblockMemory > 0 && --this.noteblockMemory == 0) this.likedNoteblock = null;
        if (this.pickupCooldown > 0) this.pickupCooldown--;
        if (this.duplicationCooldown > 0 && --this.duplicationCooldown == 0) this.dataManager.set(DATA_CAN_DUPLICATE, true);
        if (this.isDancing() && this.ticksExisted % 20 == 0 && (this.jukebox == null || this.getDistanceSqToCenter(this.jukebox) > 100.0D
                || this.world.getBlockState(this.jukebox).getBlock() != Blocks.JUKEBOX)) {
            this.jukebox = null;
            this.setDancing(false);
        }
        if (this.collects()) {
            for (EntityItem item : this.world.getEntitiesWithinAABB(EntityItem.class, this.getEntityBoundingBox().grow(1.0D))) {
                if (!item.isDead && !item.cannotPickup() && this.wants(item.getItem())) {
                    this.collect(item);
                }
            }
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.world.isRemote) {
            return;
        }
        this.lastHoldingTicks = this.holdingTicks;
        this.holdingTicks = MathHelper.clamp(this.holdingTicks + (this.hasItemInHand() ? 1.0F : -1.0F), 0.0F, 5.0F);
        if (this.isDancing()) {
            this.dancingTicks++;
            this.lastSpinningTicks = this.spinningTicks;
            this.spinningTicks = MathHelper.clamp(this.spinningTicks + (this.isSpinning() ? 1.0F : -1.0F), 0.0F, 15.0F);
        } else {
            this.dancingTicks = this.spinningTicks = this.lastSpinningTicks = 0.0F;
        }
    }

    /** An allay shines in the dark. */
    @SideOnly(Side.CLIENT)
    @Override
    public int getBrightnessForRender() {
        return super.getBrightnessForRender() & 0xFFFF0000 | 240;
    }

    public boolean hasItemInHand() {
        return !this.getHeldItemMainhand().isEmpty();
    }

    public float getHoldingProgress(float partialTicks) {
        return (this.lastHoldingTicks + (this.holdingTicks - this.lastHoldingTicks) * partialTicks) / 5.0F;
    }

    public boolean isSpinning() {
        return this.dancingTicks % 55.0F < 15.0F;
    }

    public float getSpinningProgress(float partialTicks) {
        return (this.lastSpinningTicks + (this.spinningTicks - this.lastSpinningTicks) * partialTicks) / 15.0F;
    }

    // --- music -------------------------------------------------------------------------------

    public boolean isDancing() {
        return this.dataManager.get(DATA_DANCING);
    }

    public void setDancing(boolean dancing) {
        this.dataManager.set(DATA_DANCING, dancing);
    }

    public void setJukeboxPlaying(BlockPos pos, boolean playing) {
        if (playing) {
            if (!this.isDancing()) {
                this.jukebox = pos.toImmutable();
                this.setDancing(true);
            }
        } else if (this.jukebox == null || this.jukebox.equals(pos)) {
            this.jukebox = null;
            this.setDancing(false);
        }
    }

    /** Only the note block it already likes, until it forgets it. */
    public boolean canHearNoteblock(BlockPos pos) {
        return this.likedNoteblock == null || this.likedNoteblock.equals(pos);
    }

    public void hearNoteblock(BlockPos pos) {
        if (this.canHearNoteblock(pos)) {
            this.likedNoteblock = pos.toImmutable();
            this.noteblockMemory = NOTEBLOCK_MEMORY;
        }
    }

    // --- items -------------------------------------------------------------------------------

    private static boolean isAmethystShard(ItemStack stack) {
        return !stack.isEmpty() && AMETHYST_SHARD.equals(stack.getItem().getRegistryName());
    }

    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack given = player.getHeldItem(hand);
        ItemStack held = this.getHeldItemMainhand();
        if (this.isDancing() && isAmethystShard(given) && this.dataManager.get(DATA_CAN_DUPLICATE)) {
            if (!this.world.isRemote) {
                this.duplicate();
            }
            SoundEvent chime = ForgeRegistries.SOUND_EVENTS.getValue(AMETHYST_CHIME);
            this.playInteraction(player, chime != null ? chime : SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP);
            this.take(player, given);
            return true;
        }
        if (held.isEmpty() && !given.isEmpty()) {
            ItemStack copy = given.copy();
            copy.setCount(1);
            this.setHeldItem(EnumHand.MAIN_HAND, copy);
            this.take(player, given);
            this.playInteraction(player, ModSounds.ALLAY_ITEM_GIVEN);
            this.likedPlayer = player.getUniqueID();
            return true;
        }
        if (!held.isEmpty() && hand == EnumHand.MAIN_HAND && given.isEmpty()) {
            this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
            this.playInteraction(player, ModSounds.ALLAY_ITEM_TAKEN);
            this.swingArm(EnumHand.MAIN_HAND);
            if (!this.world.isRemote) {
                this.throwItem(this.inventory.removeStackFromSlot(0), this.getPositionVector(), 0.3D, 0.3D);
                if (!player.addItemStackToInventory(held)) {
                    player.dropItem(held, false);
                }
            }
            this.likedPlayer = null;
            return true;
        }
        return super.processInteract(player, hand);
    }

    private void take(EntityPlayer player, ItemStack stack) {
        if (!player.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
    }

    private void playInteraction(EntityPlayer player, SoundEvent sound) {
        this.world.playSound(player, this.posX, this.posY, this.posZ, sound, SoundCategory.NEUTRAL, 2.0F, 1.0F);
    }

    private void duplicate() {
        EntityAllay copy = new EntityAllay(this.world);
        copy.setLocationAndAngles(this.posX, this.posY, this.posZ, this.rotationYaw, 0.0F);
        copy.enablePersistence();
        copy.startDuplicationCooldown();
        this.startDuplicationCooldown();
        this.world.spawnEntity(copy);
        this.world.setEntityState(this, EVENT_DUPLICATE);
    }

    private void startDuplicationCooldown() {
        this.duplicationCooldown = DUPLICATION_COOLDOWN;
        this.dataManager.set(DATA_CAN_DUPLICATE, false);
    }

    @Override
    public void handleStatusUpdate(byte id) {
        if (id == EVENT_DUPLICATE) {
            for (int i = 0; i < 3; i++) {
                this.world.spawnParticle(EnumParticleTypes.HEART, this.posX + (this.rand.nextDouble() - 0.5D) * this.width * 2.0D,
                        this.posY + this.rand.nextDouble() * this.height + 0.5D, this.posZ + (this.rand.nextDouble() - 0.5D) * this.width * 2.0D,
                        this.rand.nextGaussian() * 0.02D, this.rand.nextGaussian() * 0.02D, this.rand.nextGaussian() * 0.02D);
            }
        } else {
            super.handleStatusUpdate(id);
        }
    }

    private boolean collects() {
        return this.pickupCooldown <= 0 && this.hasItemInHand();
    }

    /** The same item, whatever its damage, and the same potion; there must be room for one more. */
    private boolean wants(ItemStack stack) {
        ItemStack held = this.getHeldItemMainhand();
        ItemStack stored = this.inventory.getStackInSlot(0);
        return !held.isEmpty() && held.isItemEqualIgnoreDurability(stack)
                && PotionUtils.getPotionFromItem(held) == PotionUtils.getPotionFromItem(stack)
                && (stored.isEmpty() || ItemStack.areItemsEqual(stored, stack) && ItemStack.areItemStackTagsEqual(stored, stack)
                        && stored.getCount() < stored.getMaxStackSize())
                && ForgeEventFactory.getMobGriefingEvent(this.world, this);
    }

    private void collect(EntityItem item) {
        ItemStack stack = item.getItem();
        ItemStack rest = this.inventory.addItem(stack);
        this.onItemPickup(item, stack.getCount() - rest.getCount());
        if (rest.isEmpty()) {
            item.setDead();
        } else {
            item.setItem(rest);
        }
    }

    private void throwItem(ItemStack stack, Vec3d target, double horizontal, double vertical) {
        if (stack.isEmpty()) {
            return;
        }
        EntityItem item = new EntityItem(this.world, this.posX, this.posY + this.getEyeHeight() - 0.3D, this.posZ, stack);
        // The advancement needs to know who threw it: a player name cannot have this form.
        item.setThrower(this.getUniqueID().toString());
        Vec3d direction = target.subtract(this.getPositionVector()).normalize();
        item.motionX = direction.x * horizontal;
        item.motionY = direction.y * vertical;
        item.motionZ = direction.z * horizontal;
        item.setDefaultPickupDelay();
        this.world.spawnEntity(item);
    }

    /** True for an item that an allay of this world has thrown. */
    public static boolean threw(EntityItem item) {
        try {
            return item.getThrower() != null && item.world instanceof WorldServer
                    && ((WorldServer) item.world).getEntityFromUuid(UUID.fromString(item.getThrower())) instanceof EntityAllay;
        } catch (IllegalArgumentException notAnEntity) {
            return false;
        }
    }

    @Override
    protected void dropEquipment(boolean wasRecentlyHit, int looting) {
        super.dropEquipment(wasRecentlyHit, looting);
        this.entityDropItem(this.inventory.removeStackFromSlot(0), 0.0F);
        ItemStack held = this.getHeldItemMainhand();
        if (!held.isEmpty() && !EnchantmentHelper.hasVanishingCurse(held)) {
            this.entityDropItem(held, 0.0F);
            this.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    /** No experience. */
    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 0;
    }

    /** Above the note block it heard within the last 30 seconds, or else the eyes of the player it likes. */
    @Nullable
    public Vec3d getDepositPosition() {
        if (this.likedNoteblock != null) {
            if (this.noteblockMemory > 0 && this.world.getBlockState(this.likedNoteblock).getBlock() == Blocks.NOTEBLOCK) {
                return new Vec3d(this.likedNoteblock).add(0.5D, 1.5D, 0.5D);
            }
            this.likedNoteblock = null;
        }
        EntityPlayerMP player = this.getLikedPlayer();
        return player == null ? null : player.getPositionEyes(1.0F);
    }

    /** The player who gave the item, within 64 blocks and in survival or creative mode. */
    @Nullable
    public EntityPlayerMP getLikedPlayer() {
        Entity entity = this.likedPlayer != null && this.world instanceof WorldServer ? ((WorldServer) this.world).getEntityFromUuid(this.likedPlayer) : null;
        if (entity instanceof EntityPlayerMP && entity.getDistanceSq(this) < 4096.0D) {
            EntityPlayerMP player = (EntityPlayerMP) entity;
            return player.interactionManager.survivalOrAdventure() || player.interactionManager.isCreative() ? player : null;
        }
        return null;
    }

    // --- data and sounds ---------------------------------------------------------------------

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        ItemStack stored = this.inventory.getStackInSlot(0);
        if (!stored.isEmpty()) {
            tag.setTag("Inventory", stored.writeToNBT(new NBTTagCompound()));
        }
        tag.setInteger("DuplicationCooldown", this.duplicationCooldown);
        if (this.likedPlayer != null) {
            tag.setUniqueId("LikedPlayer", this.likedPlayer);
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        this.inventory.setInventorySlotContents(0, new ItemStack(tag.getCompoundTag("Inventory")));
        this.duplicationCooldown = tag.getInteger("DuplicationCooldown");
        this.dataManager.set(DATA_CAN_DUPLICATE, this.duplicationCooldown <= 0);
        this.likedPlayer = tag.hasUniqueId("LikedPlayer") ? tag.getUniqueId("LikedPlayer") : null;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.hasItemInHand() ? ModSounds.ALLAY_AMBIENT_WITH_ITEM : ModSounds.ALLAY_AMBIENT_WITHOUT_ITEM;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.ALLAY_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ALLAY_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    // --- goals -------------------------------------------------------------------------------

    /** Flies to the closest item like the one it holds, for as long as there is room for it. */
    private static final class CollectGoal extends EntityAIBase {
        private static final double RANGE = 32.0D;

        private final EntityAllay allay;
        @Nullable
        private EntityItem item;

        CollectGoal(EntityAllay allay) {
            this.allay = allay;
            this.setMutexBits(3);
        }

        private boolean isWanted(EntityItem item) {
            return !item.isDead && item.getDistanceSq(this.allay) < RANGE * RANGE && this.allay.wants(item.getItem()) && this.allay.canEntityBeSeen(item);
        }

        @Override
        public boolean shouldExecute() {
            if (!this.allay.collects()) {
                return false;
            }
            this.item = this.allay.world.getEntitiesWithinAABB(EntityItem.class, this.allay.getEntityBoundingBox().grow(RANGE, 16.0D, RANGE), this::isWanted)
                    .stream().min(Comparator.comparingDouble(this.allay::getDistanceSq)).orElse(null);
            return this.item != null;
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.item != null && this.allay.collects() && this.isWanted(this.item);
        }

        @Override
        public void updateTask() {
            this.allay.getLookHelper().setLookPositionWithEntity(this.item, 45.0F, 90.0F);
            this.allay.getNavigator().tryMoveToEntityLiving(this.item, 1.75D);
        }

        @Override
        public void resetTask() {
            this.item = null;
            this.allay.getNavigator().clearPath();
        }
    }

    /** Throws what it collected at the note block or at the player. */
    private static final class DeliverGoal extends EntityAIBase {
        private final EntityAllay allay;

        DeliverGoal(EntityAllay allay) {
            this.allay = allay;
            this.setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return !this.allay.inventory.isEmpty() && this.allay.getDepositPosition() != null;
        }

        @Override
        public void resetTask() {
            this.allay.getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            Vec3d target = this.allay.getDepositPosition();
            if (target == null) {
                return;
            }
            this.allay.getLookHelper().setLookPosition(target.x, target.y, target.z, 45.0F, 90.0F);
            if (target.distanceTo(this.allay.getPositionEyes(1.0F)) >= 3.0D) {
                this.allay.getNavigator().tryMoveToXYZ(target.x, target.y, target.z, 2.25D);
                return;
            }
            this.allay.getNavigator().clearPath();
            ItemStack stack = this.allay.inventory.decrStackSize(0, 1);
            boolean cake = stack.getItem() == Items.CAKE;
            this.allay.throwItem(stack, target.add(0.0D, 1.0D, 0.0D), 0.2D, 0.3D);
            World world = this.allay.world;
            if (world.getTotalWorldTime() % 7L == 0L && world.rand.nextDouble() < 0.9D) {
                world.playSound(null, this.allay.posX, this.allay.posY, this.allay.posZ, ModSounds.ALLAY_ITEM_THROWN, SoundCategory.NEUTRAL, 1.0F,
                        THROW_PITCHES[world.rand.nextInt(THROW_PITCHES.length)]);
            }
            EntityPlayerMP player = this.allay.getLikedPlayer();
            if (cake && player != null && world.getBlockState(new BlockPos(target).down()).getBlock() == Blocks.NOTEBLOCK) {
                WildAdvancements.ALLAY_DELIVER_CAKE.trigger(player);
            }
            this.allay.pickupCooldown = PICKUP_COOLDOWN_AFTER_THROW;
        }
    }

    /** Comes back within 4 blocks of the player or the note block once it is 16 blocks away. */
    private static final class FollowGoal extends EntityAIBase {
        private final EntityAllay allay;

        FollowGoal(EntityAllay allay) {
            this.allay = allay;
            this.setMutexBits(3);
        }

        private boolean isFartherThan(double distance) {
            Vec3d target = this.allay.getDepositPosition();
            return target != null && this.allay.getPositionVector().distanceTo(target) >= distance;
        }

        @Override
        public boolean shouldExecute() {
            return this.isFartherThan(16.0D);
        }

        @Override
        public boolean shouldContinueExecuting() {
            return this.isFartherThan(4.0D);
        }

        @Override
        public void resetTask() {
            this.allay.getNavigator().clearPath();
        }

        @Override
        public void updateTask() {
            Vec3d target = this.allay.getDepositPosition();
            if (target != null) {
                this.allay.getLookHelper().setLookPosition(target.x, target.y, target.z, 45.0F, 90.0F);
                this.allay.getNavigator().tryMoveToXYZ(target.x, target.y, target.z, 2.25D);
            }
        }
    }
}

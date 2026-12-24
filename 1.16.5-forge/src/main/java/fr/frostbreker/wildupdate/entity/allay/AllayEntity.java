package fr.frostbreker.wildupdate.entity.allay;

import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.util.ResourceLocation;
import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.CreatureEntity;
import net.minecraft.entity.EntitySize;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.Pose;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.controller.FlyingMovementController;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAtGoal;
import net.minecraft.entity.ai.goal.PanicGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionUtils;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.pathfinding.FlyingPathNavigator;
import net.minecraft.pathfinding.PathNavigator;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3i;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.ForgeEventFactory;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

public class AllayEntity extends CreatureEntity {
    private static final DataParameter<Boolean> DATA_DANCING =
            EntityDataManager.defineId(AllayEntity.class, DataSerializers.BOOLEAN);
    private static final DataParameter<Boolean> DATA_CAN_DUPLICATE =
            EntityDataManager.defineId(AllayEntity.class, DataSerializers.BOOLEAN);

    private static final ResourceLocation AMETHYST_SHARD_ID = new ResourceLocation("cavesandcliffs", "amethyst_shard");
    private static final ResourceLocation AMETHYST_CHIME_ID = new ResourceLocation("cavesandcliffs", "block.amethyst_block.chime");

    private static final Vector3i ITEM_PICKUP_REACH = new Vector3i(1, 1, 1);
    private static final int DUPLICATION_COOLDOWN_TICKS = 6000;
    private static final int NOTEBLOCK_MEMORY_TICKS = 600;
    private static final float[] THROW_SOUND_PITCHES = new float[]{
            0.5625F, 0.625F, 0.75F, 0.9375F, 1.0F, 1.0F, 1.125F, 1.25F,
            1.5F, 1.875F, 2.0F, 2.25F, 2.5F, 3.0F, 3.75F, 4.0F
    };

    private final Inventory inventory = new Inventory(1);
    @Nullable
    private UUID likedPlayer;
    @Nullable
    private BlockPos likedNoteblock;
    private int likedNoteblockCooldown;
    private int itemPickupCooldown;
    private long duplicationCooldown;
    @Nullable
    private BlockPos jukeboxPos;

    private float holdingItemAnimationTicks;
    private float holdingItemAnimationTicks0;
    private float dancingAnimationTicks;
    private float spinningAnimationTicks;
    private float spinningAnimationTicks0;

    public AllayEntity(EntityType<? extends CreatureEntity> type, World level) {
        super(type, level);
        this.moveControl = new FlyingMovementController(this, 20, true);
        this.setCanPickUpLoot(true);
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return CreatureEntity.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.FLYING_SPEED, 0.1D)
                .add(Attributes.MOVEMENT_SPEED, 0.1D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DANCING, false);
        this.entityData.define(DATA_CAN_DUPLICATE, true);
    }

    @Override
    protected PathNavigator createNavigation(World level) {
        FlyingPathNavigator nav = new FlyingPathNavigator(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new SwimGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 2.5D));
        this.goalSelector.addGoal(2, new AllayCollectItemGoal(this));
        this.goalSelector.addGoal(3, new AllayDeliverItemGoal(this));
        this.goalSelector.addGoal(4, new AllayFollowLikedGoal(this));
        this.goalSelector.addGoal(5, new LookAtGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntitySize dimensions) {
        return dimensions.height * 0.6F;
    }

    /** The player who gave the item cannot hurt the allay. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof PlayerEntity && ((PlayerEntity) source.getEntity()).getUUID().equals(this.likedPlayer)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    public boolean canTakeItem(ItemStack stack) {
        return false;
    }

    @Override
    public Vector3d getLeashOffset() {
        return new Vector3d(0.0D, this.getEyeHeight() * 0.6D, this.getBbWidth() * 0.1D);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void travel(Vector3d travelVector) {
        if (this.isEffectiveAi() || this.isControlledByLocalInstance()) {
            if (this.isInWater()) {
                this.moveRelative(0.02F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
            } else if (this.isInLava()) {
                this.moveRelative(0.02F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.5D));
            } else {
                this.moveRelative(this.getSpeed(), travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.91D));
            }
        }
        this.calculateEntityAnimation(this, false);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level.isClientSide && this.isAlive() && this.tickCount % 10 == 0) {
            this.heal(1.0F);
        }
        if (!this.level.isClientSide) {
            if (this.likedNoteblockCooldown > 0) {
                this.likedNoteblockCooldown--;
                if (this.likedNoteblockCooldown == 0) {
                    this.likedNoteblock = null;
                }
            }
            if (this.itemPickupCooldown > 0) {
                this.itemPickupCooldown--;
            }
            if (this.duplicationCooldown > 0L) {
                this.duplicationCooldown--;
                if (this.duplicationCooldown == 0L) {
                    this.entityData.set(DATA_CAN_DUPLICATE, true);
                }
            }
            if (this.isDancing() && this.tickCount % 20 == 0) {
                if (this.jukeboxPos == null
                        || !this.jukeboxPos.closerThan(this.position(), 10.0D)
                        || !this.level.getBlockState(this.jukeboxPos).is(Blocks.JUKEBOX)) {
                    this.setDancing(false);
                    this.jukeboxPos = null;
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level.isClientSide) {
            this.holdingItemAnimationTicks0 = this.holdingItemAnimationTicks;
            if (this.hasItemInHand()) {
                this.holdingItemAnimationTicks = MathHelper.clamp(this.holdingItemAnimationTicks + 1.0F, 0.0F, 5.0F);
            } else {
                this.holdingItemAnimationTicks = MathHelper.clamp(this.holdingItemAnimationTicks - 1.0F, 0.0F, 5.0F);
            }

            if (this.isDancing()) {
                this.dancingAnimationTicks++;
                this.spinningAnimationTicks0 = this.spinningAnimationTicks;
                if (this.isSpinning()) {
                    this.spinningAnimationTicks++;
                } else {
                    this.spinningAnimationTicks--;
                }
                this.spinningAnimationTicks = MathHelper.clamp(this.spinningAnimationTicks, 0.0F, 15.0F);
            } else {
                this.dancingAnimationTicks = 0.0F;
                this.spinningAnimationTicks = 0.0F;
                this.spinningAnimationTicks0 = 0.0F;
            }
        }
    }

    public boolean hasItemInHand() {
        return !this.getItemInHand(Hand.MAIN_HAND).isEmpty();
    }

    public float getHoldingItemAnimationProgress(float partialTick) {
        return MathHelper.lerp(partialTick, this.holdingItemAnimationTicks0, this.holdingItemAnimationTicks) / 5.0F;
    }

    public boolean isDancing() {
        return this.entityData.get(DATA_DANCING);
    }

    public void setDancing(boolean dancing) {
        if (!this.level.isClientSide) {
            this.entityData.set(DATA_DANCING, dancing);
        }
    }

    public boolean isSpinning() {
        float phase = this.dancingAnimationTicks % 55.0F;
        return phase < 15.0F;
    }

    public float getSpinningProgress(float partialTick) {
        return MathHelper.lerp(partialTick, this.spinningAnimationTicks0, this.spinningAnimationTicks) / 15.0F;
    }

    public boolean canDuplicate() {
        return this.entityData.get(DATA_CAN_DUPLICATE);
    }

    public void setJukeboxPlaying(BlockPos pos, boolean playing) {
        if (playing) {
            if (!this.isDancing()) {
                this.jukeboxPos = pos.immutable();
                this.setDancing(true);
            }
        } else if (pos.equals(this.jukeboxPos) || this.jukeboxPos == null) {
            this.jukeboxPos = null;
            this.setDancing(false);
        }
    }

    /** Only the note block it already likes, until it forgets it. */
    public boolean canHearNoteblock(BlockPos pos) {
        return this.likedNoteblock == null || this.likedNoteblock.equals(pos);
    }

    public void hearNoteblock(BlockPos pos) {
        if (this.likedNoteblock == null || this.likedNoteblock.equals(pos)) {
            this.likedNoteblock = pos.immutable();
            this.likedNoteblockCooldown = NOTEBLOCK_MEMORY_TICKS;
        }
    }

    private static boolean isAmethystShard(ItemStack stack) {
        Item amethyst = ForgeRegistries.ITEMS.getValue(AMETHYST_SHARD_ID);
        return !stack.isEmpty() && amethyst != null && amethyst != Items.AIR && stack.getItem() == amethyst;
    }

    @Override
    protected ActionResultType mobInteract(PlayerEntity player, Hand hand) {
        ItemStack playerStack = player.getItemInHand(hand);
        ItemStack heldStack = this.getItemInHand(Hand.MAIN_HAND);

        if (this.isDancing() && isAmethystShard(playerStack) && this.canDuplicate()) {
            this.duplicateAllay();
            this.level.broadcastEntityEvent(this, (byte) 18);
            SoundEvent chime = ForgeRegistries.SOUND_EVENTS.getValue(AMETHYST_CHIME_ID);
            this.level.playSound(player, this, chime != null ? chime : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundCategory.NEUTRAL, 2.0F, 1.0F);
            if (!player.abilities.instabuild) {
                playerStack.shrink(1);
            }
            return ActionResultType.SUCCESS;
        }

        if (heldStack.isEmpty() && !playerStack.isEmpty()) {
            ItemStack copy = playerStack.copy();
            copy.setCount(1);
            this.setItemInHand(Hand.MAIN_HAND, copy);
            if (!player.abilities.instabuild) {
                playerStack.shrink(1);
            }
            this.level.playSound(player, this, ModSounds.ALLAY_ITEM_GIVEN.get(), SoundCategory.NEUTRAL, 2.0F, 1.0F);
            this.likedPlayer = player.getUUID();
            return ActionResultType.SUCCESS;
        }

        if (!heldStack.isEmpty() && hand == Hand.MAIN_HAND && playerStack.isEmpty()) {
            this.setItemSlot(EquipmentSlotType.MAINHAND, ItemStack.EMPTY);
            this.level.playSound(player, this, ModSounds.ALLAY_ITEM_TAKEN.get(), SoundCategory.NEUTRAL, 2.0F, 1.0F);
            this.swing(Hand.MAIN_HAND);
            for (ItemStack invStack : this.inventory.removeAllItems()) {
                this.throwItem(invStack, this.position(), 0.3D, 0.3D);
            }
            this.likedPlayer = null;
            player.addItem(heldStack);
            return ActionResultType.SUCCESS;
        }

        return super.mobInteract(player, hand);
    }

    private void duplicateAllay() {
        AllayEntity copy = ModEntities.ALLAY.get().create(this.level);
        if (copy != null) {
            copy.moveTo(this.position());
            copy.setPersistenceRequired();
            copy.resetDuplicationCooldown();
            this.resetDuplicationCooldown();
            this.level.addFreshEntity(copy);
        }
    }

    private void resetDuplicationCooldown() {
        this.duplicationCooldown = DUPLICATION_COOLDOWN_TICKS;
        this.entityData.set(DATA_CAN_DUPLICATE, false);
    }

    @Override
    public boolean canPickUpLoot() {
        return this.itemPickupCooldown <= 0 && this.hasItemInHand();
    }

    protected Vector3i getPickupReach() {
        return ITEM_PICKUP_REACH;
    }

    @Override
    public boolean wantsToPickUp(ItemStack stack) {
        ItemStack held = this.getItemInHand(Hand.MAIN_HAND);
        return !held.isEmpty()
                && held.sameItemStackIgnoreDurability(stack)
                && PotionUtils.getPotion(held) == PotionUtils.getPotion(stack)
                && this.inventory.canAddItem(stack)
                && ForgeEventFactory.getMobGriefingEvent(this.level, this);
    }

    @Override
    protected void pickUpItem(ItemEntity itemEntity) {
        ItemStack stack = itemEntity.getItem();
        if (this.wantsToPickUp(stack)) {
            this.onItemPickup(itemEntity);
            int before = stack.getCount();
            ItemStack remainder = this.inventory.addItem(stack);
            this.take(itemEntity, before - remainder.getCount());
            if (remainder.isEmpty()) {
                itemEntity.remove();
            } else {
                itemEntity.setItem(remainder);
            }
        }
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        for (ItemStack stack : this.inventory.removeAllItems()) {
            this.spawnAtLocation(stack);
        }
        ItemStack held = this.getItemBySlot(EquipmentSlotType.MAINHAND);
        if (!held.isEmpty() && !EnchantmentHelper.hasVanishingCurse(held)) {
            this.spawnAtLocation(held);
            this.setItemSlot(EquipmentSlotType.MAINHAND, ItemStack.EMPTY);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 18) {
            for (int i = 0; i < 3; i++) {
                this.level.addParticle(ParticleTypes.HEART,
                        this.getRandomX(1.0D), this.getRandomY() + 0.5D, this.getRandomZ(1.0D),
                        this.random.nextGaussian() * 0.02D, this.random.nextGaussian() * 0.02D, this.random.nextGaussian() * 0.02D);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Inventory", this.inventory.createTag());
        tag.putLong("DuplicationCooldown", this.duplicationCooldown);
        tag.putBoolean("CanDuplicate", this.canDuplicate());
        if (this.likedPlayer != null) {
            tag.putUUID("LikedPlayer", this.likedPlayer);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        this.inventory.fromTag(tag.getList("Inventory", 10));
        this.duplicationCooldown = tag.getLong("DuplicationCooldown");
        this.entityData.set(DATA_CAN_DUPLICATE, !tag.contains("CanDuplicate") || tag.getBoolean("CanDuplicate"));
        if (tag.hasUUID("LikedPlayer")) {
            this.likedPlayer = tag.getUUID("LikedPlayer");
        }
    }

    /** Above the note block it heard within the last 30 seconds, or else the eyes of the player it likes. */
    @Nullable
    public Vector3d getDepositPosition() {
        if (this.likedNoteblock != null) {
            if (this.likedNoteblockCooldown > 0 && this.level.getBlockState(this.likedNoteblock).is(Blocks.NOTE_BLOCK)) {
                return Vector3d.atCenterOf(this.likedNoteblock.above());
            }
            this.likedNoteblock = null;
        }
        ServerPlayerEntity player = this.getLikedPlayer();
        return player == null ? null : player.getEyePosition(1.0F);
    }

    /** The player who gave the item, within 64 blocks and in survival or creative mode. */
    @Nullable
    public ServerPlayerEntity getLikedPlayer() {
        Entity entity = this.likedPlayer != null && this.level instanceof ServerWorld
                ? ((ServerWorld) this.level).getEntity(this.likedPlayer) : null;
        if (entity instanceof ServerPlayerEntity && entity.closerThan(this, 64.0D)) {
            ServerPlayerEntity player = (ServerPlayerEntity) entity;
            return player.gameMode.isSurvival() || player.gameMode.isCreative() ? player : null;
        }
        return null;
    }

    private void throwItem(ItemStack stack, Vector3d target, double horizontal, double vertical) {
        ItemEntity thrown = new ItemEntity(this.level, this.getX(), this.getEyeY() - 0.3D, this.getZ(), stack);
        thrown.setThrower(this.getUUID());
        thrown.setDeltaMovement(target.subtract(this.position()).normalize().multiply(horizontal, vertical, horizontal));
        thrown.setDefaultPickUpDelay();
        this.level.addFreshEntity(thrown);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.hasItemInHand()
                ? ModSounds.ALLAY_AMBIENT_WITH_ITEM.get()
                : ModSounds.ALLAY_AMBIENT_WITHOUT_ITEM.get();
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.ALLAY_HURT.get();
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.ALLAY_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected boolean shouldDropExperience() {
        return false;
    }

    /** Flies to the closest item like the one it holds, for as long as there is room for it. */
    private static class AllayCollectItemGoal extends Goal {
        private static final double RANGE = 32.0D;
        private final AllayEntity allay;
        @Nullable
        private ItemEntity targetItem;

        AllayCollectItemGoal(AllayEntity allay) {
            this.allay = allay;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isWanted(ItemEntity item) {
            return item.isAlive() && item.closerThan(this.allay, RANGE) && this.allay.wantsToPickUp(item.getItem())
                    && this.allay.canSee(item);
        }

        @Override
        public boolean canUse() {
            if (!this.allay.canPickUpLoot() || (this.allay.tickCount + this.allay.getId()) % 5 != 0) {
                return false;
            }
            List<ItemEntity> items = this.allay.level.getEntitiesOfClass(ItemEntity.class,
                    this.allay.getBoundingBox().inflate(RANGE, 16.0D, RANGE), this::isWanted);
            this.targetItem = items.stream().min(Comparator.comparingDouble(this.allay::distanceToSqr)).orElse(null);
            return this.targetItem != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.targetItem != null && this.allay.canPickUpLoot() && this.isWanted(this.targetItem);
        }

        @Override
        public void tick() {
            if (this.targetItem != null) {
                this.allay.getLookControl().setLookAt(this.targetItem, 45.0F, 90.0F);
                this.allay.getNavigation().moveTo(this.targetItem, 1.75D);
            }
        }

        @Override
        public void stop() {
            this.targetItem = null;
            this.allay.getNavigation().stop();
        }
    }

    /** Throws what it collected at the note block or at the player. */
    private static class AllayDeliverItemGoal extends Goal {
        private final AllayEntity allay;

        AllayDeliverItemGoal(AllayEntity allay) {
            this.allay = allay;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !this.allay.inventory.isEmpty() && this.allay.getDepositPosition() != null;
        }

        @Override
        public void stop() {
            this.allay.getNavigation().stop();
        }

        @Override
        public void tick() {
            Vector3d target = this.allay.getDepositPosition();
            if (target == null) {
                return;
            }
            this.allay.getLookControl().setLookAt(target.x, target.y, target.z, 45.0F, 90.0F);
            if (target.distanceTo(this.allay.getEyePosition(1.0F)) >= 3.0D) {
                this.allay.getNavigation().moveTo(target.x, target.y, target.z, 2.25D);
                return;
            }
            this.allay.getNavigation().stop();
            ItemStack stack = this.allay.inventory.removeItem(0, 1);
            if (stack.isEmpty()) {
                return;
            }
            boolean cake = stack.getItem() == Items.CAKE;
            this.allay.throwItem(stack, target.add(0.0D, 1.0D, 0.0D), 0.2D, 0.3D);
            if (this.allay.level.getGameTime() % 7L == 0L && this.allay.level.random.nextDouble() < 0.9D) {
                float pitch = THROW_SOUND_PITCHES[this.allay.level.random.nextInt(THROW_SOUND_PITCHES.length)];
                this.allay.level.playSound(null, this.allay, ModSounds.ALLAY_ITEM_THROWN.get(), SoundCategory.NEUTRAL, 1.0F, pitch);
            }
            ServerPlayerEntity player = this.allay.getLikedPlayer();
            if (cake && player != null
                    && this.allay.level.getBlockState(new BlockPos(target).below()).is(Blocks.NOTE_BLOCK)) {
                ModCriteriaTriggers.ALLAY_DELIVER_CAKE.trigger(player);
            }
            this.allay.itemPickupCooldown = 60;
        }
    }

    /** Comes back within 4 blocks of the player or the note block once it is 16 blocks away. */
    private static class AllayFollowLikedGoal extends Goal {
        private final AllayEntity allay;

        AllayFollowLikedGoal(AllayEntity allay) {
            this.allay = allay;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Vector3d target = this.allay.getDepositPosition();
            return target != null && !this.allay.position().closerThan(target, 16.0D);
        }

        @Override
        public boolean canContinueToUse() {
            Vector3d target = this.allay.getDepositPosition();
            return target != null && !this.allay.position().closerThan(target, 4.0D);
        }

        @Override
        public void stop() {
            this.allay.getNavigation().stop();
        }

        @Override
        public void tick() {
            Vector3d target = this.allay.getDepositPosition();
            if (target != null) {
                this.allay.getLookControl().setLookAt(target.x, target.y, target.z, 45.0F, 90.0F);
                this.allay.getNavigation().moveTo(target.x, target.y, target.z, 2.25D);
            }
        }
    }
}

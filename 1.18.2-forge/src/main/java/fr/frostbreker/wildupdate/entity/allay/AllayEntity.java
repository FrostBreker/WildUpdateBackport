package fr.frostbreker.wildupdate.entity.allay;

import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

public class AllayEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> DATA_DANCING =
            SynchedEntityData.defineId(AllayEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CAN_DUPLICATE =
            SynchedEntityData.defineId(AllayEntity.class, EntityDataSerializers.BOOLEAN);

    private static final Vec3i ITEM_PICKUP_REACH = new Vec3i(1, 1, 1);
    private static final int DUPLICATION_COOLDOWN_TICKS = 6000;
    private static final int NOTEBLOCK_MEMORY_TICKS = 600;
    private static final float[] THROW_SOUND_PITCHES = new float[]{
            0.5625F, 0.625F, 0.75F, 0.9375F, 1.0F, 1.0F, 1.125F, 1.25F,
            1.5F, 1.875F, 2.0F, 2.25F, 2.5F, 3.0F, 3.75F, 4.0F
    };

    private final SimpleContainer inventory = new SimpleContainer(1);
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

    public AllayEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setCanPickUpLoot(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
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
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 2.5D));
        this.goalSelector.addGoal(2, new AllayCollectItemGoal(this));
        this.goalSelector.addGoal(3, new AllayDeliverItemGoal(this));
        this.goalSelector.addGoal(4, new AllayFollowLikedGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.6F;
    }

    /** The player who gave the item cannot hurt the allay. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player && player.getUUID().equals(this.likedPlayer)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    public boolean isFlapping() {
        return !this.isOnGround();
    }

    @Override
    public boolean canTakeItem(ItemStack stack) {
        return false;
    }

    @Override
    public Vec3 getLeashOffset() {
        return new Vec3(0.0D, this.getEyeHeight() * 0.6D, this.getBbWidth() * 0.1D);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public void travel(Vec3 travelVector) {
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
                        || !this.jukeboxPos.closerToCenterThan(this.position(), 10.0D)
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
                this.holdingItemAnimationTicks = Mth.clamp(this.holdingItemAnimationTicks + 1.0F, 0.0F, 5.0F);
            } else {
                this.holdingItemAnimationTicks = Mth.clamp(this.holdingItemAnimationTicks - 1.0F, 0.0F, 5.0F);
            }

            if (this.isDancing()) {
                this.dancingAnimationTicks++;
                this.spinningAnimationTicks0 = this.spinningAnimationTicks;
                if (this.isSpinning()) {
                    this.spinningAnimationTicks++;
                } else {
                    this.spinningAnimationTicks--;
                }
                this.spinningAnimationTicks = Mth.clamp(this.spinningAnimationTicks, 0.0F, 15.0F);
            } else {
                this.dancingAnimationTicks = 0.0F;
                this.spinningAnimationTicks = 0.0F;
                this.spinningAnimationTicks0 = 0.0F;
            }
        }
    }

    public boolean hasItemInHand() {
        return !this.getItemInHand(InteractionHand.MAIN_HAND).isEmpty();
    }

    public float getHoldingItemAnimationProgress(float partialTick) {
        return Mth.lerp(partialTick, this.holdingItemAnimationTicks0, this.holdingItemAnimationTicks) / 5.0F;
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
        return Mth.lerp(partialTick, this.spinningAnimationTicks0, this.spinningAnimationTicks) / 15.0F;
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

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack playerStack = player.getItemInHand(hand);
        ItemStack heldStack = this.getItemInHand(InteractionHand.MAIN_HAND);

        if (this.isDancing() && playerStack.is(Items.AMETHYST_SHARD) && this.canDuplicate()) {
            this.duplicateAllay();
            this.level.broadcastEntityEvent(this, (byte) 18);
            this.level.playSound(player, this, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 2.0F, 1.0F);
            if (!player.getAbilities().instabuild) {
                playerStack.shrink(1);
            }
            return InteractionResult.SUCCESS;
        }

        if (heldStack.isEmpty() && !playerStack.isEmpty()) {
            ItemStack copy = playerStack.copy();
            copy.setCount(1);
            this.setItemInHand(InteractionHand.MAIN_HAND, copy);
            if (!player.getAbilities().instabuild) {
                playerStack.shrink(1);
            }
            this.level.playSound(player, this, ModSounds.ALLAY_ITEM_GIVEN.get(), SoundSource.NEUTRAL, 2.0F, 1.0F);
            this.likedPlayer = player.getUUID();
            return InteractionResult.SUCCESS;
        }

        if (!heldStack.isEmpty() && hand == InteractionHand.MAIN_HAND && playerStack.isEmpty()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            this.level.playSound(player, this, ModSounds.ALLAY_ITEM_TAKEN.get(), SoundSource.NEUTRAL, 2.0F, 1.0F);
            this.swing(InteractionHand.MAIN_HAND);
            for (ItemStack invStack : this.inventory.removeAllItems()) {
                this.throwItem(invStack, this.position(), 0.3D, 0.3D);
            }
            this.likedPlayer = null;
            player.addItem(heldStack);
            return InteractionResult.SUCCESS;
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

    protected Vec3i getPickupReach() {
        return ITEM_PICKUP_REACH;
    }

    @Override
    public boolean wantsToPickUp(ItemStack stack) {
        ItemStack held = this.getItemInHand(InteractionHand.MAIN_HAND);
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
                itemEntity.discard();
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
        ItemStack held = this.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!held.isEmpty() && !EnchantmentHelper.hasVanishingCurse(held)) {
            this.spawnAtLocation(held);
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Inventory", this.inventory.createTag());
        tag.putLong("DuplicationCooldown", this.duplicationCooldown);
        tag.putBoolean("CanDuplicate", this.canDuplicate());
        if (this.likedPlayer != null) {
            tag.putUUID("LikedPlayer", this.likedPlayer);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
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
    public Vec3 getDepositPosition() {
        if (this.likedNoteblock != null) {
            if (this.likedNoteblockCooldown > 0 && this.level.getBlockState(this.likedNoteblock).is(Blocks.NOTE_BLOCK)) {
                return Vec3.atCenterOf(this.likedNoteblock.above());
            }
            this.likedNoteblock = null;
        }
        ServerPlayer player = this.getLikedPlayer();
        return player == null ? null : player.getEyePosition();
    }

    /** The player who gave the item, within 64 blocks and in survival or creative mode. */
    @Nullable
    public ServerPlayer getLikedPlayer() {
        if (this.likedPlayer != null && this.level instanceof ServerLevel serverLevel
                && serverLevel.getEntity(this.likedPlayer) instanceof ServerPlayer player
                && (player.gameMode.isSurvival() || player.gameMode.isCreative()) && player.closerThan(this, 64.0D)) {
            return player;
        }
        return null;
    }

    private void throwItem(ItemStack stack, Vec3 target, double horizontal, double vertical) {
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
                    && this.allay.hasLineOfSight(item);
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
        public boolean requiresUpdateEveryTick() {
            return true;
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
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            this.allay.getNavigation().stop();
        }

        @Override
        public void tick() {
            Vec3 target = this.allay.getDepositPosition();
            if (target == null) {
                return;
            }
            this.allay.getLookControl().setLookAt(target.x, target.y, target.z, 45.0F, 90.0F);
            if (target.distanceTo(this.allay.getEyePosition()) >= 3.0D) {
                this.allay.getNavigation().moveTo(target.x, target.y, target.z, 2.25D);
                return;
            }
            this.allay.getNavigation().stop();
            ItemStack stack = this.allay.inventory.removeItem(0, 1);
            if (stack.isEmpty()) {
                return;
            }
            boolean cake = stack.is(Items.CAKE);
            this.allay.throwItem(stack, target.add(0.0D, 1.0D, 0.0D), 0.2D, 0.3D);
            if (this.allay.level.getGameTime() % 7L == 0L && this.allay.level.random.nextDouble() < 0.9D) {
                float pitch = THROW_SOUND_PITCHES[this.allay.level.random.nextInt(THROW_SOUND_PITCHES.length)];
                this.allay.level.playSound(null, this.allay, ModSounds.ALLAY_ITEM_THROWN.get(), SoundSource.NEUTRAL, 1.0F, pitch);
            }
            ServerPlayer player = this.allay.getLikedPlayer();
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
            Vec3 target = this.allay.getDepositPosition();
            return target != null && !this.allay.position().closerThan(target, 16.0D);
        }

        @Override
        public boolean canContinueToUse() {
            Vec3 target = this.allay.getDepositPosition();
            return target != null && !this.allay.position().closerThan(target, 4.0D);
        }

        @Override
        public void stop() {
            this.allay.getNavigation().stop();
        }

        @Override
        public void tick() {
            Vec3 target = this.allay.getDepositPosition();
            if (target != null) {
                this.allay.getLookControl().setLookAt(target.x, target.y, target.z, 45.0F, 90.0F);
                this.allay.getNavigation().moveTo(target.x, target.y, target.z, 2.25D);
            }
        }
    }
}

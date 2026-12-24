package fr.frostbreker.wildupdate.entity;

import net.minecraftforge.common.util.ITeleporter;
import net.minecraft.world.server.ServerWorld;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.monster.piglin.PiglinTasks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.inventory.container.ChestContainer;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Hand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public class WildChestBoatEntity extends WildBoatEntity implements IInventory, INamedContainerProvider {
    private static final int CONTAINER_SIZE = 27;
    private NonNullList<ItemStack> itemStacks = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    private boolean dropContents = true;

    public WildChestBoatEntity(EntityType<? extends WildChestBoatEntity> type, World level) {
        super(type, level);
    }

    public WildChestBoatEntity(World level, double x, double y, double z) {
        this(ModEntities.CHEST_BOAT.get(), level);
        this.setPos(x, y, z);
        this.xo = x;
        this.yo = y;
        this.zo = z;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty() && !this.isEyeInFluid(FluidTags.WATER);
    }

    @Override
    public void positionRider(Entity passenger) {
        if (this.hasPassenger(passenger)) {
            float xOffset = 0.15F;
            float yOffset = (float) ((this.removed ? 0.01D : this.getPassengersRidingOffset()) + passenger.getMyRidingOffset());
            Vector3d vec = (new Vector3d(xOffset, 0.0D, 0.0D))
                    .yRot(-this.yRot * ((float) Math.PI / 180F) - ((float) Math.PI / 2F));
            passenger.setPos(this.getX() + vec.x, this.getY() + yOffset, this.getZ() + vec.z);
            passenger.yRot += this.yRot - this.yRotO;
            passenger.setYHeadRot(passenger.getYHeadRot() + this.yRot - this.yRotO);
            this.clampRotation(passenger);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        ItemStackHelper.saveAllItems(tag, this.itemStacks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        this.itemStacks = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        ItemStackHelper.loadAllItems(tag, this.itemStacks);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean result = super.hurt(source, amount);
        if (result && !this.level.isClientSide && this.removed && this.level.getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            if (source.getDirectEntity() instanceof PlayerEntity) {
                PiglinTasks.angerNearbyPiglins((PlayerEntity) source.getDirectEntity(), true);
            }
        }
        return result;
    }

    @Override
    public void remove(boolean keepData) {
        if (this.dropContents && !this.removed && !this.level.isClientSide) {
            InventoryHelper.dropContents(this.level, this, this);
        }
        super.remove(keepData);
    }

    /** The boat that arrives in the other dimension holds the items. */
    @Nullable
    @Override
    public Entity changeDimension(ServerWorld level, ITeleporter teleporter) {
        this.dropContents = false;
        return super.changeDimension(level, teleporter);
    }

    @Override
    public ActionResultType interact(PlayerEntity player, Hand hand) {
        if (this.canAddPassenger(player) && !player.isSecondaryUseActive()) {
            return super.interact(player, hand);
        }
        if (!this.level.isClientSide) {
            this.openChestMenu(player);
        }
        return ActionResultType.sidedSuccess(this.level.isClientSide);
    }

    public void openChestMenu(PlayerEntity player) {
        player.openMenu(this);
        if (!player.level.isClientSide) {
            PiglinTasks.angerNearbyPiglins(player, true);
        }
    }

    @Override
    public Item getDropItem() {
        String wood = this.getWildWoodType();
        if ("oak".equals(wood)) return ModItems.OAK_CHEST_BOAT.get();
        if ("spruce".equals(wood)) return ModItems.SPRUCE_CHEST_BOAT.get();
        if ("birch".equals(wood)) return ModItems.BIRCH_CHEST_BOAT.get();
        if ("jungle".equals(wood)) return ModItems.JUNGLE_CHEST_BOAT.get();
        if ("acacia".equals(wood)) return ModItems.ACACIA_CHEST_BOAT.get();
        if ("dark_oak".equals(wood)) return ModItems.DARK_OAK_CHEST_BOAT.get();
        return ModItems.MANGROVE_CHEST_BOAT.get();
    }

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.itemStacks) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.itemStacks.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        return ItemStackHelper.removeItem(this.itemStacks, slot, amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = this.itemStacks.get(slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        this.itemStacks.set(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.itemStacks.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return !this.removed && this.position().closerThan(player.position(), 8.0D);
    }

    @Override
    public void clearContent() {
        this.itemStacks.clear();
    }

    @Nullable
    @Override
    public Container createMenu(int containerId, PlayerInventory playerInventory, PlayerEntity player) {
        return ChestContainer.threeRows(containerId, playerInventory, this);
    }
}

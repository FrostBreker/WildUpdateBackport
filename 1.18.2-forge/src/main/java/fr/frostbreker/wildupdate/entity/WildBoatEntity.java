package fr.frostbreker.wildupdate.entity;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.entity.item.ItemEntity;
import javax.annotation.Nullable;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.NetworkHooks;

public class WildBoatEntity extends Boat {
    private static final EntityDataAccessor<String> DATA_WOOD_TYPE =
            SynchedEntityData.defineId(WildBoatEntity.class, EntityDataSerializers.STRING);

    public WildBoatEntity(EntityType<? extends Boat> type, Level level) {
        super(type, level);
    }

    public WildBoatEntity(Level level, double x, double y, double z) {
        this(ModEntities.BOAT.get(), level);
        this.setPos(x, y, z);
        this.xo = x;
        this.yo = y;
        this.zo = z;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_WOOD_TYPE, "mangrove");
    }

    public String getWildWoodType() {
        return this.entityData.get(DATA_WOOD_TYPE);
    }

    public void setWildWoodType(String woodType) {
        this.entityData.set(DATA_WOOD_TYPE, woodType);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("WildWoodType", this.getWildWoodType());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("WildWoodType", 8)) {
            this.setWildWoodType(tag.getString("WildWoodType"));
        }
    }

    @Override
    public Item getDropItem() {
        return switch (this.getWildWoodType()) {
            case "oak" -> Items.OAK_BOAT;
            case "spruce" -> Items.SPRUCE_BOAT;
            case "birch" -> Items.BIRCH_BOAT;
            case "jungle" -> Items.JUNGLE_BOAT;
            case "acacia" -> Items.ACACIA_BOAT;
            case "dark_oak" -> Items.DARK_OAK_BOAT;
            default -> ModItems.MANGROVE_BOAT.get();
        };
    }

    /** A boat broken by a fall leaves planks of its own wood. */
    @Nullable
    @Override
    public ItemEntity spawnAtLocation(ItemLike item) {
        return super.spawnAtLocation(item == this.getBoatType().getPlanks() ? this.getPlanksBlock() : item);
    }

    public Block getPlanksBlock() {
        return switch (this.getWildWoodType()) {
            case "oak" -> Blocks.OAK_PLANKS;
            case "spruce" -> Blocks.SPRUCE_PLANKS;
            case "birch" -> Blocks.BIRCH_PLANKS;
            case "jungle" -> Blocks.JUNGLE_PLANKS;
            case "acacia" -> Blocks.ACACIA_PLANKS;
            case "dark_oak" -> Blocks.DARK_OAK_PLANKS;
            default -> ModBlocks.MANGROVE_PLANKS.get();
        };
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}

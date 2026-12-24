package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.util.IItemProvider;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.block.Block;
import javax.annotation.Nullable;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

public class WildBoatEntity extends BoatEntity {
    private static final DataParameter<String> DATA_WOOD_TYPE =
            EntityDataManager.defineId(WildBoatEntity.class, DataSerializers.STRING);

    public WildBoatEntity(EntityType<? extends BoatEntity> type, World level) {
        super(type, level);
    }

    public WildBoatEntity(World level, double x, double y, double z) {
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
    protected void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("WildWoodType", this.getWildWoodType());
    }

    @Override
    protected void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("WildWoodType", 8)) {
            this.setWildWoodType(tag.getString("WildWoodType"));
        }
    }

    /** A boat broken by a fall leaves planks of its own wood. */
    @Nullable
    @Override
    public ItemEntity spawnAtLocation(IItemProvider item) {
        return super.spawnAtLocation(item == this.getBoatType().getPlanks() ? this.getPlanksBlock() : item);
    }

    private Block getPlanksBlock() {
        for (BoatEntity.Type type : BoatEntity.Type.values()) {
            if (type.getName().equals(this.getWildWoodType())) {
                return type.getPlanks();
            }
        }
        return ModBlocks.MANGROVE_PLANKS.get();
    }

    @Override
    public Item getDropItem() {
        String wood = this.getWildWoodType();
        if ("oak".equals(wood)) return Items.OAK_BOAT;
        if ("spruce".equals(wood)) return Items.SPRUCE_BOAT;
        if ("birch".equals(wood)) return Items.BIRCH_BOAT;
        if ("jungle".equals(wood)) return Items.JUNGLE_BOAT;
        if ("acacia".equals(wood)) return Items.ACACIA_BOAT;
        if ("dark_oak".equals(wood)) return Items.DARK_OAK_BOAT;
        return ModItems.MANGROVE_BOAT.get();
    }

    @Override
    public IPacket<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}

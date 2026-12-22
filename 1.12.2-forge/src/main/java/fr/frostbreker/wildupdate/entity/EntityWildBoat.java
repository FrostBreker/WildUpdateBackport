package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.world.World;

public class EntityWildBoat extends EntityBoat {
    private static final DataParameter<String> WOOD_TYPE =
            EntityDataManager.createKey(EntityWildBoat.class, DataSerializers.STRING);

    public EntityWildBoat(World worldIn) {
        super(worldIn);
    }

    public EntityWildBoat(World worldIn, double x, double y, double z) {
        super(worldIn, x, y, z);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(WOOD_TYPE, "mangrove");
    }

    public String getWildWoodType() {
        return this.dataManager.get(WOOD_TYPE);
    }

    public void setWildWoodType(String type) {
        this.dataManager.set(WOOD_TYPE, type != null ? type : "mangrove");
    }

    @Override
    public Item getItemBoat() {
        return ModItems.MANGROVE_BOAT;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setString("WildWood", this.getWildWoodType());
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        if (compound.hasKey("WildWood")) {
            this.setWildWoodType(compound.getString("WildWood"));
        }
    }
}

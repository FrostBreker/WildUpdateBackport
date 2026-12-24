package fr.frostbreker.wildupdate.entity;

import net.minecraft.item.ItemStack;
import net.minecraft.init.Blocks;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.block.BlockPlanks;
import fr.frostbreker.wildupdate.init.ModBlocks;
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

    /** A boat broken by a fall leaves planks of its own wood. */
    @Override
    public EntityItem entityDropItem(ItemStack stack, float offsetY) {
        if (stack.getItem() == Item.getItemFromBlock(Blocks.PLANKS)) {
            stack = this.getPlanks(stack.getCount());
        }
        return super.entityDropItem(stack, offsetY);
    }

    private ItemStack getPlanks(int count) {
        for (BlockPlanks.EnumType type : BlockPlanks.EnumType.values()) {
            if (type.getName().equals(this.getWildWoodType())) {
                return new ItemStack(Blocks.PLANKS, count, type.getMetadata());
            }
        }
        return new ItemStack(ModBlocks.MANGROVE_PLANKS, count);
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

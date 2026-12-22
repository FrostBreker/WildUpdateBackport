package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public class EntityWildChestBoat extends EntityWildBoat {
    private final InventoryBasic inventory = new InventoryBasic("container.chest", false, 27);

    public EntityWildChestBoat(World worldIn) {
        super(worldIn);
    }

    public EntityWildChestBoat(World worldIn, double x, double y, double z) {
        super(worldIn, x, y, z);
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (player.isSneaking()) {
            if (!this.world.isRemote) {
                player.displayGUIChest(this.inventory);
            }
            return true;
        }
        return super.processInitialInteract(player, hand);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean deadBefore = this.isDead;
        boolean res = super.attackEntityFrom(source, amount);
        if (!deadBefore && this.isDead && !this.world.isRemote) {
            InventoryHelper.dropInventoryItems(this.world, this, this.inventory);
        }
        return res;
    }

    @Override
    public Item getItemBoat() {
        switch (this.getWildWoodType()) {
            case "oak": return ModItems.OAK_CHEST_BOAT;
            case "spruce": return ModItems.SPRUCE_CHEST_BOAT;
            case "birch": return ModItems.BIRCH_CHEST_BOAT;
            case "jungle": return ModItems.JUNGLE_CHEST_BOAT;
            case "acacia": return ModItems.ACACIA_CHEST_BOAT;
            case "dark_oak": return ModItems.DARK_OAK_CHEST_BOAT;
            default: return ModItems.MANGROVE_CHEST_BOAT;
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < this.inventory.getSizeInventory(); i++) {
            ItemStack stack = this.inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                NBTTagCompound slot = new NBTTagCompound();
                slot.setByte("Slot", (byte) i);
                stack.writeToNBT(slot);
                list.appendTag(slot);
            }
        }
        compound.setTag("Items", list);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        NBTTagList list = compound.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound slot = list.getCompoundTagAt(i);
            int idx = slot.getByte("Slot") & 255;
            if (idx < this.inventory.getSizeInventory()) {
                this.inventory.setInventorySlotContents(idx, new ItemStack(slot));
            }
        }
    }
}

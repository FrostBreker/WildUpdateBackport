package fr.frostbreker.wildupdate.item;

import fr.frostbreker.wildupdate.entity.EntityWildBoat;
import fr.frostbreker.wildupdate.entity.EntityWildChestBoat;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class ItemWildBoat extends Item {
    private final boolean hasChest;
    private final String woodType;

    public ItemWildBoat(boolean hasChest, String woodType) {
        this.hasChest = hasChest;
        this.woodType = woodType;
        this.setMaxStackSize(1);
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack stack = playerIn.getHeldItem(handIn);
        Vec3d eye = playerIn.getPositionEyes(1.0F);
        Vec3d look = playerIn.getLook(1.0F);
        RayTraceResult hit = worldIn.rayTraceBlocks(eye, eye.add(look.scale(5.0D)), true);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        if (!worldIn.isRemote) {
            EntityWildBoat boat = this.hasChest
                    ? new EntityWildChestBoat(worldIn, hit.hitVec.x, hit.hitVec.y, hit.hitVec.z)
                    : new EntityWildBoat(worldIn, hit.hitVec.x, hit.hitVec.y, hit.hitVec.z);
            boat.setWildWoodType(this.woodType);
            boat.rotationYaw = playerIn.rotationYaw;
            worldIn.spawnEntity(boat);
            if (!playerIn.capabilities.isCreativeMode) {
                stack.shrink(1);
            }
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}

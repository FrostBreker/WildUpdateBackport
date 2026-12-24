package fr.frostbreker.wildupdate.item;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.stats.StatList;
import net.minecraft.entity.Entity;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.block.material.Material;
import net.minecraft.block.BlockDispenser;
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
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(this, new Dispense());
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
        for (Entity entity : worldIn.getEntitiesWithinAABBExcludingEntity(playerIn, playerIn.getEntityBoundingBox().expand(look.x * 5.0D, look.y * 5.0D, look.z * 5.0D).grow(1.0D))) {
            if (entity.canBeCollidedWith() && entity.getEntityBoundingBox().grow(entity.getCollisionBorderSize()).contains(eye)) {
                return new ActionResult<>(EnumActionResult.PASS, stack);
            }
        }
        boolean water = worldIn.getBlockState(hit.getBlockPos()).getMaterial() == Material.WATER;
        EntityWildBoat boat = this.createBoat(worldIn, hit.hitVec.x, water ? hit.hitVec.y - 0.12D : hit.hitVec.y, hit.hitVec.z, playerIn.rotationYaw);
        if (!worldIn.getCollisionBoxes(boat, boat.getEntityBoundingBox().grow(-0.1D)).isEmpty()) {
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        if (!worldIn.isRemote) {
            worldIn.spawnEntity(boat);
        }
        if (!playerIn.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        playerIn.addStat(StatList.getObjectUseStats(this));
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    private EntityWildBoat createBoat(World world, double x, double y, double z, float yaw) {
        EntityWildBoat boat = this.hasChest ? new EntityWildChestBoat(world, x, y, z) : new EntityWildBoat(world, x, y, z);
        boat.setWildWoodType(this.woodType);
        boat.rotationYaw = yaw;
        return boat;
    }

    /** Puts the boat on the water in front of the dispenser. */
    private final class Dispense extends BehaviorDefaultDispenseItem {
        private final BehaviorDefaultDispenseItem drop = new BehaviorDefaultDispenseItem();

        @Override
        protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            EnumFacing facing = source.getBlockState().getValue(BlockDispenser.FACING);
            World world = source.getWorld();
            BlockPos front = source.getBlockPos().offset(facing);
            Material material = world.getBlockState(front).getMaterial();
            double rise = material == Material.WATER ? 1.0D : 0.0D;
            if (material != Material.WATER && (material != Material.AIR || world.getBlockState(front.down()).getMaterial() != Material.WATER)) {
                return this.drop.dispense(source, stack);
            }
            world.spawnEntity(ItemWildBoat.this.createBoat(world, source.getX() + facing.getXOffset() * 1.125D, source.getY() + facing.getYOffset() * 1.125D + rise,
                    source.getZ() + facing.getZOffset() * 1.125D, facing.getHorizontalAngle()));
            stack.shrink(1);
            return stack;
        }

        @Override
        protected void playDispenseSound(IBlockSource source) {
            source.getWorld().playEvent(1000, source.getBlockPos(), 0);
        }
    }
}

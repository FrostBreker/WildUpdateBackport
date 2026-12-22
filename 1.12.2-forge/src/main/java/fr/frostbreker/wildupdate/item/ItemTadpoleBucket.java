package fr.frostbreker.wildupdate.item;

import fr.frostbreker.wildupdate.entity.EntityTadpole;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ItemTadpoleBucket extends Item {
    public ItemTadpoleBucket() {
        this.setMaxStackSize(1);
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        BlockPos target = pos.offset(facing);
        if (!worldIn.isRemote) {
            if (worldIn.isAirBlock(target)) {
                worldIn.setBlockState(target, Blocks.FLOWING_WATER.getDefaultState(), 3);
            }
            EntityTadpole tadpole = new EntityTadpole(worldIn);
            ItemStack stack = player.getHeldItem(hand);
            if (stack.hasTagCompound() && stack.getTagCompound().hasKey("Age")) {
                tadpole.setAge(stack.getTagCompound().getInteger("Age"));
            }
            if (stack.hasDisplayName()) tadpole.setCustomNameTag(stack.getDisplayName());
            tadpole.setPosition(target.getX() + 0.5D, target.getY() + 0.1D, target.getZ() + 0.5D);
            tadpole.enablePersistence();
            worldIn.spawnEntity(tadpole);
            worldIn.playSound(null, target, ModSounds.BUCKET_EMPTY_TADPOLE, SoundCategory.NEUTRAL, 1.0F, 1.0F);
            if (!player.capabilities.isCreativeMode) {
                player.setHeldItem(hand, new ItemStack(Items.BUCKET));
            }
        }
        return EnumActionResult.SUCCESS;
    }
}

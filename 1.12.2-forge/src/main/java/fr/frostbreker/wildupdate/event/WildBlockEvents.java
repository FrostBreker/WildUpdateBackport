package fr.frostbreker.wildupdate.event;

import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class WildBlockEvents {
    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        ItemStack stack = event.getItemStack();
        EntityPlayer player = event.getEntityPlayer();
        IBlockState state = world.getBlockState(pos);

        // Water bottle on dirt/coarse dirt -> mud
        if (stack.getItem() == Items.POTIONITEM && PotionUtils.getPotionFromItem(stack) == PotionTypes.WATER) {
            if (state.getBlock() == Blocks.DIRT && state.getValue(BlockDirt.VARIANT) != BlockDirt.DirtType.PODZOL) {
                if (!world.isRemote) {
                    world.setBlockState(pos, ModBlocks.MUD.getDefaultState(), 3);
                    world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    if (!player.capabilities.isCreativeMode) {
                        stack.shrink(1);
                        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                        if (stack.isEmpty()) {
                            player.setHeldItem(event.getHand(), bottle);
                        } else if (!player.inventory.addItemStackToInventory(bottle)) {
                            player.dropItem(bottle, false);
                        }
                    }
                }
                player.swingArm(event.getHand());
                event.setCanceled(true);
                return;
            }
        }

        // Axe stripping mangrove log / wood
        if (stack.getItem() instanceof ItemAxe) {
            Block stripped = null;
            if (state.getBlock() == ModBlocks.MANGROVE_LOG) {
                stripped = ModBlocks.STRIPPED_MANGROVE_LOG;
            } else if (state.getBlock() == ModBlocks.MANGROVE_WOOD) {
                stripped = ModBlocks.STRIPPED_MANGROVE_WOOD;
            }
            if (stripped != null) {
                if (!world.isRemote) {
                    world.setBlockState(pos, stripped.getDefaultState().withProperty(
                            BlockRotatedPillar.AXIS, state.getValue(BlockRotatedPillar.AXIS)), 11);
                    world.playSound(null, pos, SoundEvents.BLOCK_WOOD_BREAK, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    if (!player.capabilities.isCreativeMode) {
                        stack.damageItem(1, player);
                    }
                }
                player.swingArm(event.getHand());
                event.setCanceled(true);
            }
        }
    }
}

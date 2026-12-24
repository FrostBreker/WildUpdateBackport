package fr.frostbreker.wildupdate.event;

import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import fr.frostbreker.wildupdate.item.ItemWildBoat;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.world.WorldServer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumActionResult;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.stats.StatList;
import net.minecraft.item.Item;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.block.BlockDispenser;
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
    /** A dispenser empties a water bottle on dirt too. */
    public static void registerWaterBottleBehaviour() {
        IBehaviorDispenseItem other = BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(Items.POTIONITEM);
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(Items.POTIONITEM, (source, stack) -> {
            World world = source.getWorld();
            BlockPos target = source.getBlockPos().offset(source.getBlockState().getValue(BlockDispenser.FACING));
            if (PotionUtils.getPotionFromItem(stack) != PotionTypes.WATER || !turnsIntoMud(world.getBlockState(target))) {
                return other.dispense(source, stack);
            }
            turnIntoMud(world, target);
            stack.shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (stack.isEmpty()) {
                return bottle;
            }
            TileEntityDispenser dispenser = source.getBlockTileEntity();
            if (dispenser.addItemStack(bottle) < 0) {
                new BehaviorDefaultDispenseItem().dispense(source, bottle);
            }
            return stack;
        });
    }

    private static boolean turnsIntoMud(IBlockState state) {
        return state.getBlock() == Blocks.DIRT && state.getValue(BlockDirt.VARIANT) != BlockDirt.DirtType.PODZOL;
    }

    private static void turnIntoMud(World world, BlockPos pos) {
        world.setBlockState(pos, ModBlocks.MUD.getDefaultState(), 3);
        world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.PLAYERS, 1.0F, 1.0F);
        world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
        ((WorldServer) world).spawnParticle(EnumParticleTypes.WATER_SPLASH, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 5, 0.3D, 0.0D, 0.3D, 1.0D);
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        ItemStack stack = event.getItemStack();
        EntityPlayer player = event.getEntityPlayer();
        IBlockState state = world.getBlockState(pos);

        // Water bottle on dirt/coarse dirt -> mud
        if (stack.getItem() == Items.POTIONITEM && PotionUtils.getPotionFromItem(stack) == PotionTypes.WATER && event.getFace() != EnumFacing.DOWN) {
            if (turnsIntoMud(state)) {
                if (!world.isRemote) {
                    turnIntoMud(world, pos);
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

        if (stack.getItem() == Item.getItemFromBlock(ModBlocks.MANGROVE_PROPAGULE) && state.getBlock() == Blocks.FLOWER_POT) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileEntityFlowerPot && ((TileEntityFlowerPot) tile).getFlowerItemStack().isEmpty()) {
                if (!world.isRemote) {
                    world.setBlockState(pos, ModBlocks.POTTED_MANGROVE_PROPAGULE.getDefaultState(), 3);
                    player.addStat(StatList.FLOWER_POTTED);
                    if (!player.capabilities.isCreativeMode) {
                        stack.shrink(1);
                    }
                }
                player.swingArm(event.getHand());
                event.setCanceled(true);
                event.setCancellationResult(EnumActionResult.SUCCESS);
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

    @SubscribeEvent
    public void onFuel(FurnaceFuelBurnTimeEvent event) {
        Item item = event.getItemStack().getItem();
        if (item == Item.getItemFromBlock(ModBlocks.MANGROVE_SLAB)) {
            event.setBurnTime(150);
        } else if (item == Item.getItemFromBlock(ModBlocks.MANGROVE_BUTTON) || item == Item.getItemFromBlock(ModBlocks.MANGROVE_PROPAGULE)) {
            event.setBurnTime(100);
        } else if (item == ModItems.MANGROVE_SIGN) {
            event.setBurnTime(200);
        } else if (item instanceof ItemWildBoat) {
            event.setBurnTime(400);
        }
    }
}

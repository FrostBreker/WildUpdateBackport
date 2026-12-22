package fr.frostbreker.wildupdate.event;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RotatedPillarBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.PotionUtils;
import net.minecraft.potion.Potions;
import net.minecraft.stats.Stats;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.DrinkHelper;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class WildBlockEvents {

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() != Items.POTION || PotionUtils.getPotion(stack) != Potions.WATER) {
            return;
        }
        if (event.getFace() == Direction.DOWN) {
            return;
        }

        World world = event.getWorld();
        BlockPos pos = event.getPos();
        BlockState state = world.getBlockState(pos);
        if (!state.is(Blocks.DIRT) && !state.is(Blocks.COARSE_DIRT) && !state.is(ModTags.Blocks.CONVERTABLE_TO_MUD)) {
            return;
        }

        PlayerEntity player = event.getPlayer();
        world.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundCategory.PLAYERS, 1.0F, 1.0F);
        player.setItemInHand(event.getHand(), DrinkHelper.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));

        if (!world.isClientSide && world instanceof ServerWorld) {
            ServerWorld serverWorld = (ServerWorld) world;
            for (int i = 0; i < 5; i++) {
                serverWorld.sendParticles(
                        ParticleTypes.SPLASH,
                        pos.getX() + world.random.nextDouble(),
                        pos.getY() + 1.0D,
                        pos.getZ() + world.random.nextDouble(),
                        1, 0.0D, 0.0D, 0.0D, 1.0D
                );
            }
        }

        world.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
        world.setBlockAndUpdate(pos, ModBlocks.MUD.get().defaultBlockState());

        event.setCanceled(true);
        event.setCancellationResult(ActionResultType.sidedSuccess(world.isClientSide));
    }

    @SubscribeEvent
    public void onBlockToolInteract(BlockEvent.BlockToolInteractEvent event) {
        if (event.getToolType() != ToolType.AXE) {
            return;
        }
        BlockState state = event.getState();
        if (state.is(ModBlocks.MANGROVE_LOG.get())) {
            event.setFinalState(ModBlocks.STRIPPED_MANGROVE_LOG.get().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)));
        } else if (state.is(ModBlocks.MANGROVE_WOOD.get())) {
            event.setFinalState(ModBlocks.STRIPPED_MANGROVE_WOOD.get().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)));
        }
    }
}

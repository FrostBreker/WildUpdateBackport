package fr.frostbreker.wildupdate.item;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;

/** 1.19: a dispensed water bottle turns the dirt in front into mud and leaves the empty bottle; other potions are thrown out as items. */
public class WaterBottleDispenseBehavior extends DefaultDispenseItemBehavior {
    @Override
    protected ItemStack execute(BlockSource source, ItemStack stack) {
        ServerLevel level = source.getLevel();
        BlockPos dispenser = source.getPos();
        BlockPos target = dispenser.relative(source.getBlockState().getValue(DispenserBlock.FACING));
        if (PotionUtils.getPotion(stack) != Potions.WATER || !level.getBlockState(target).is(ModTags.Blocks.CONVERTABLE_TO_MUD)) {
            return super.execute(source, stack);
        }
        for (int i = 0; i < 5; i++) {
            level.sendParticles(ParticleTypes.SPLASH,
                    dispenser.getX() + level.random.nextDouble(), dispenser.getY() + 1.0D, dispenser.getZ() + level.random.nextDouble(),
                    1, 0.0D, 0.0D, 0.0D, 1.0D);
        }
        level.playSound(null, dispenser, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(null, GameEvent.FLUID_PLACE, dispenser);
        level.setBlockAndUpdate(target, ModBlocks.MUD.get().defaultBlockState());
        return new ItemStack(Items.GLASS_BOTTLE);
    }
}

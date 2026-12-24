package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.block.DispenserBlock;
import net.minecraft.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.PotionUtils;
import net.minecraft.potion.Potions;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;

/** 1.19: a dispensed water bottle turns the dirt in front into mud and leaves the empty bottle; other potions are thrown out as items. */
public class WaterBottleDispenseBehavior extends DefaultDispenseItemBehavior {
    @Override
    protected ItemStack execute(IBlockSource source, ItemStack stack) {
        ServerWorld level = source.getLevel();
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
        level.playSound(null, dispenser, SoundEvents.BOTTLE_EMPTY, SoundCategory.BLOCKS, 1.0F, 1.0F);
        Vibrations.post(level, WildGameEvents.FLUID_PLACE, dispenser, null, null);
        level.setBlockAndUpdate(target, ModBlocks.MUD.get().defaultBlockState());
        return new ItemStack(Items.GLASS_BOTTLE);
    }
}

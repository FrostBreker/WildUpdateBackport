package fr.frostbreker.wildupdate.item;

import fr.frostbreker.wildupdate.entity.EntityTadpole;
import fr.frostbreker.wildupdate.init.ModCreativeTabs;
import fr.frostbreker.wildupdate.init.ModSounds;
import javax.annotation.Nullable;
import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Places its water like a water bucket, with the tadpole in it. */
public class ItemTadpoleBucket extends ItemBucket {
    /** The place where the water of the current click went. The client and the server click in threads of their own. */
    private static final ThreadLocal<BlockPos> PLACED = new ThreadLocal<>();

    public ItemTadpoleBucket() {
        super(Blocks.FLOWING_WATER);
        this.setContainerItem(Items.BUCKET);
        this.setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack bucket = player.getHeldItem(hand).copy();
        PLACED.remove();
        ActionResult<ItemStack> result = super.onItemRightClick(world, player, hand);
        if (result.getType() == EnumActionResult.SUCCESS && PLACED.get() != null) {
            release(world, PLACED.get(), bucket);
        }
        PLACED.remove();
        return result;
    }

    private static void release(World world, BlockPos pos, ItemStack bucket) {
        if (!world.isRemote) {
            EntityTadpole tadpole = new EntityTadpole(world);
            tadpole.setLocationAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, world.rand.nextFloat() * 360.0F, 0.0F);
            tadpole.loadFromBucket(bucket);
            world.spawnEntity(tadpole);
        }
    }

    @Override
    public boolean tryPlaceContainedLiquid(@Nullable EntityPlayer player, World world, BlockPos pos) {
        if (!super.tryPlaceContainedLiquid(player, world, pos)) {
            return false;
        }
        world.playSound(player, pos, ModSounds.BUCKET_EMPTY_TADPOLE, SoundCategory.NEUTRAL, 1.0F, 1.0F);
        PLACED.set(pos.toImmutable());
        return true;
    }

    /** A dispenser empties the bucket in front of it. */
    public static final class Dispense extends BehaviorDefaultDispenseItem {
        private final BehaviorDefaultDispenseItem drop = new BehaviorDefaultDispenseItem();

        @Override
        protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            BlockPos pos = source.getBlockPos().offset(source.getBlockState().getValue(BlockDispenser.FACING));
            if (!((ItemTadpoleBucket) stack.getItem()).tryPlaceContainedLiquid(null, source.getWorld(), pos)) {
                return this.drop.dispense(source, stack);
            }
            release(source.getWorld(), pos, stack);
            return new ItemStack(Items.BUCKET);
        }
    }
}

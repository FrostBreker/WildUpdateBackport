package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.fluid.Fluid;
import net.minecraft.item.FishBucketItem;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import java.util.function.Supplier;

public class TadpoleBucketItem extends FishBucketItem {
    private final Supplier<? extends EntityType<?>> entityTypeSupplier;
    private final String featureId;

    public TadpoleBucketItem(Supplier<? extends EntityType<?>> entityType, Supplier<? extends Fluid> fluid, Properties properties, String featureId) {
        super(entityType, fluid, properties);
        this.entityTypeSupplier = entityType;
        this.featureId = featureId;
    }

    @Override
    public void checkExtraContent(World level, ItemStack stack, BlockPos pos) {
        if (level instanceof ServerWorld) {
            Entity entity = this.entityTypeSupplier.get().spawn((ServerWorld) level, stack, null, pos, SpawnReason.BUCKET, true, false);
            if (entity instanceof TadpoleEntity) {
                TadpoleEntity tadpole = (TadpoleEntity) entity;
                tadpole.setFromBucket(true);
                CompoundNBT tag = stack.getTag();
                if (tag != null && tag.contains("Age")) {
                    tadpole.setAge(tag.getInt("Age"));
                }
            }
        }
    }

    @Override
    public void fillItemCategory(ItemGroup group, NonNullList<ItemStack> items) {
        if (this.allowdedIn(group)) {
            CreativeVisibilityHelper.acceptIfAvailable(items, this, featureId, null);
        }
    }
}

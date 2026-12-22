package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.NonNullList;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class WildSpawnEggItem extends SpawnEggItem {
    private final Supplier<? extends EntityType<?>> typeSupplier;
    private final String featureId;

    @SuppressWarnings("deprecation")
    public WildSpawnEggItem(Supplier<? extends EntityType<?>> typeSupplier, int primaryColor, int secondaryColor, Properties properties, String featureId) {
        super(null, primaryColor, secondaryColor, properties);
        this.typeSupplier = typeSupplier;
        this.featureId = featureId;
    }

    @Override
    public EntityType<?> getType(@Nullable CompoundNBT tag) {
        if (tag != null && tag.contains("EntityTag", 10)) {
            CompoundNBT entityTag = tag.getCompound("EntityTag");
            if (entityTag.contains("id", 8)) {
                return EntityType.byString(entityTag.getString("id")).orElse(this.typeSupplier.get());
            }
        }
        return this.typeSupplier.get();
    }

    @Override
    public void fillItemCategory(ItemGroup group, NonNullList<ItemStack> items) {
        if (this.allowdedIn(group)) {
            CreativeVisibilityHelper.acceptIfAvailable(items, this, featureId, null);
        }
    }
}

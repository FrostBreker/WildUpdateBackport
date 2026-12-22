package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import net.minecraft.core.NonNullList;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.RecordItem;

import java.util.function.Supplier;

public class WildRecordItem extends RecordItem {
    private final String featureId;

    public WildRecordItem(int comparatorValue, Supplier<SoundEvent> soundSupplier, Properties builder, String featureId) {
        super(comparatorValue, soundSupplier, builder);
        this.featureId = featureId;
    }

    @Override
    public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> items) {
        if (this.allowdedIn(tab)) {
            CreativeVisibilityHelper.acceptIfAvailable(items, this, featureId, null);
        }
    }
}

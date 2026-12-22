package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MusicDiscItem;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundEvent;

import java.util.function.Supplier;

public class WildRecordItem extends MusicDiscItem {
    private final String featureId;

    public WildRecordItem(int comparatorValue, Supplier<SoundEvent> soundSupplier, Properties builder, String featureId) {
        super(comparatorValue, soundSupplier, builder);
        this.featureId = featureId;
    }

    @Override
    public void fillItemCategory(ItemGroup tab, NonNullList<ItemStack> items) {
        if (this.allowdedIn(tab)) {
            CreativeVisibilityHelper.acceptIfAvailable(items, this, featureId, null);
        }
    }
}

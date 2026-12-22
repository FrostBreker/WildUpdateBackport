package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;

public class WildSimpleItem extends Item {
    private final String featureId;

    public WildSimpleItem(Properties properties, String featureId) {
        super(properties);
        this.featureId = featureId;
    }

    @Override
    public void fillItemCategory(ItemGroup tab, NonNullList<ItemStack> items) {
        if (this.allowdedIn(tab)) {
            CreativeVisibilityHelper.acceptIfAvailable(items, this, featureId, null);
        }
    }
}

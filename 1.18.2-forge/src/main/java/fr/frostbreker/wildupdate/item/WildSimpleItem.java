package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class WildSimpleItem extends Item {
    private final String featureId;

    public WildSimpleItem(Properties properties, String featureId) {
        super(properties);
        this.featureId = featureId;
    }

    @Override
    public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> items) {
        if (this.allowdedIn(tab)) {
            CreativeVisibilityHelper.acceptIfAvailable(items, this, featureId, null);
        }
    }
}

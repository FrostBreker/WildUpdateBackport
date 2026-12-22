package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import net.minecraft.block.Block;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SignItem;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.util.NonNullList;

import javax.annotation.Nullable;

public class WildSignItem extends SignItem {
    private final String featureId;
    private final int burnTime;

    public WildSignItem(Properties properties, Block standingBlock, Block wallBlock, String featureId, int burnTime) {
        super(properties, standingBlock, wallBlock);
        this.featureId = featureId;
        this.burnTime = burnTime;
    }

    @Override
    public void fillItemCategory(ItemGroup tab, NonNullList<ItemStack> items) {
        if (this.allowdedIn(tab)) {
            CreativeVisibilityHelper.acceptIfAvailable(items, this, featureId, null);
        }
    }

    @Override
    public int getBurnTime(ItemStack itemStack, @Nullable IRecipeType<?> recipeType) {
        return burnTime > 0 ? burnTime : super.getBurnTime(itemStack, recipeType);
    }
}

package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import net.minecraft.block.Block;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TallBlockItem;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.util.NonNullList;

import javax.annotation.Nullable;

public class WildDoubleHighBlockItem extends TallBlockItem {
    private final String featureId;
    private final int burnTime;

    public WildDoubleHighBlockItem(Block block, Properties properties, String featureId, int burnTime) {
        super(block, properties);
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

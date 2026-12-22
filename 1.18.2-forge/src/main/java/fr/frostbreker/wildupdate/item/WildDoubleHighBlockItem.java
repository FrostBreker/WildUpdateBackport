package fr.frostbreker.wildupdate.item;

import fr.frostbreker.frostbackport.api.CreativeVisibilityHelper;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;

public class WildDoubleHighBlockItem extends DoubleHighBlockItem {
    private final String featureId;
    private final int burnTime;

    public WildDoubleHighBlockItem(Block block, Properties properties, String featureId, int burnTime) {
        super(block, properties);
        this.featureId = featureId;
        this.burnTime = burnTime;
    }

    @Override
    public void fillItemCategory(CreativeModeTab tab, NonNullList<ItemStack> items) {
        if (this.allowdedIn(tab)) {
            CreativeVisibilityHelper.acceptIfAvailable(items, this, featureId, null);
        }
    }

    @Override
    public int getBurnTime(ItemStack itemStack, @Nullable RecipeType<?> recipeType) {
        return burnTime > 0 ? burnTime : super.getBurnTime(itemStack, recipeType);
    }
}

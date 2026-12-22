package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;

public final class ModCreativeTabs {
    public static final CreativeTabs WILD_UPDATE_TAB = new CreativeTabs(WildUpdateMod.MOD_ID) {
        @Override
        public ItemStack createIcon() {
            return new ItemStack(ModBlocks.SCULK_CATALYST);
        }
    };

    private ModCreativeTabs() {
    }
}

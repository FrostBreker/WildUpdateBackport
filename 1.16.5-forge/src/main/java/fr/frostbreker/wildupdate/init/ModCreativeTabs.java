package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;

public final class ModCreativeTabs {
    public static final ItemGroup WILD_UPDATE_TAB = new ItemGroup(WildUpdateMod.MOD_ID) {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.SCULK_CATALYST.get());
        }
    };

    private ModCreativeTabs() {
    }
}

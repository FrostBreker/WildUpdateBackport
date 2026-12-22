package fr.frostbreker.wildupdate.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemRecord;
import net.minecraft.util.SoundEvent;

public class ItemWildRecord extends ItemRecord {
    public ItemWildRecord(String name, SoundEvent sound) {
        super(name, sound);
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }
}

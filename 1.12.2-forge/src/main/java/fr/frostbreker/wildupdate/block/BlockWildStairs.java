package fr.frostbreker.wildupdate.block;

import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;

public class BlockWildStairs extends BlockStairs {
    public BlockWildStairs(IBlockState modelState) {
        super(modelState);
        this.useNeighborBrightness = true;
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }
}

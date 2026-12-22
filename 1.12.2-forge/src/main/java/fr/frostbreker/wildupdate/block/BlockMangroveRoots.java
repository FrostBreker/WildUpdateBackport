package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.BlockRenderLayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class BlockMangroveRoots extends Block {
    public BlockMangroveRoots() {
        super(Material.WOOD, MapColor.OBSIDIAN);
        this.setHardness(0.7F);
        this.setResistance(3.5F);
        this.setSoundType(ModSounds.SOUND_TYPE_MANGROVE_ROOTS);
        this.setHarvestLevel("axe", 0);
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }
}

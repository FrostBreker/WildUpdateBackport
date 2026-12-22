package fr.frostbreker.wildupdate.block;

import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;

public class BlockWildPillar extends BlockRotatedPillar {
    public BlockWildPillar(Material material, MapColor color, float hardness, float resistance, SoundType sound, String tool, CreativeTabs tab) {
        super(material, color);
        this.setHardness(hardness);
        this.setResistance(resistance);
        this.setSoundType(sound);
        if (tool != null) {
            this.setHarvestLevel(tool, 0);
        }
        this.setCreativeTab(tab);
    }
}

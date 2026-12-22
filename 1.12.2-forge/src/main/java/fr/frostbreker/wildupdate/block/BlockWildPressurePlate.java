package fr.frostbreker.wildupdate.block;

import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;

public class BlockWildPressurePlate extends BlockPressurePlate {
    public BlockWildPressurePlate() {
        super(Material.WOOD, Sensitivity.EVERYTHING);
        this.setHardness(0.5F);
        this.setSoundType(SoundType.WOOD);
    }
}

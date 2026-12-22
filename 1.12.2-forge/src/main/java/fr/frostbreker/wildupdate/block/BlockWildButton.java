package fr.frostbreker.wildupdate.block;

import net.minecraft.block.BlockButtonWood;
import net.minecraft.block.SoundType;

public class BlockWildButton extends BlockButtonWood {
    public BlockWildButton() {
        super();
        this.setHardness(0.5F);
        this.setSoundType(SoundType.WOOD);
    }
}

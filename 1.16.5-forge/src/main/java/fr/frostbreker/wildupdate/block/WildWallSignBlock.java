package fr.frostbreker.wildupdate.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.WallSignBlock;
import net.minecraft.block.WoodType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockReader;

public class WildWallSignBlock extends WallSignBlock {
    public WildWallSignBlock(AbstractBlock.Properties properties, WoodType woodType) {
        super(properties, woodType);
    }

    @Override
    public TileEntity newBlockEntity(IBlockReader world) {
        return new WildSignTileEntity();
    }
}

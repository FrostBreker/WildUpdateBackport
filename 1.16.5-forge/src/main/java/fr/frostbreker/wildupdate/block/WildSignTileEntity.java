package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModTileEntities;
import net.minecraft.tileentity.SignTileEntity;
import net.minecraft.tileentity.TileEntityType;

public class WildSignTileEntity extends SignTileEntity {
    @Override
    public TileEntityType<?> getType() {
        return ModTileEntities.SIGN.get();
    }
}

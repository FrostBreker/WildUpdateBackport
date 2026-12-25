package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModTileEntities;
import net.minecraft.tileentity.SignTileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.math.AxisAlignedBB;

public class WildSignTileEntity extends SignTileEntity {
    @Override
    public TileEntityType<?> getType() {
        return ModTileEntities.SIGN.get();
    }

    /** The game takes the shape of collisions, which a sign does not have: then it may vanish when the player looks along an axis. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.worldPosition);
    }
}

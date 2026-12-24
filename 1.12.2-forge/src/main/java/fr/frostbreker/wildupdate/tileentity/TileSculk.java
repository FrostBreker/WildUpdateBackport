package fr.frostbreker.wildupdate.tileentity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Stays in place while its block only changes its state. */
public abstract class TileSculk extends TileEntity {
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    protected IBlockState state() {
        return this.world.getBlockState(this.pos);
    }
}

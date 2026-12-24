package fr.frostbreker.wildupdate.tileentity;

import fr.frostbreker.wildupdate.block.BlockSculkCatalyst;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import fr.frostbreker.wildupdate.world.GenWorld;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;

public class TileSculkCatalyst extends TileSculk implements ITickable {
    public static final int LISTENER_RANGE = 8;

    private final SculkSpreader spreader = SculkSpreader.createLevelSpreader();

    @Override
    public void update() {
        if (!this.world.isRemote && !this.spreader.getCursors().isEmpty()) {
            this.spreader.updateCursors(GenWorld.live(this.world), this.pos, this.world.rand, true);
            this.markDirty();
        }
    }

    public void onEntityDieNearby(BlockPos deathPos, int experience) {
        if (experience > 0) {
            this.spreader.addCursors(deathPos, experience);
        }
        IBlockState state = this.state();
        if (state.getBlock() instanceof BlockSculkCatalyst) {
            BlockSculkCatalyst.bloom(this.world, this.pos, state);
        }
        this.markDirty();
    }

    public SculkSpreader getSpreader() {
        return this.spreader;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.spreader.load(tag);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        this.spreader.save(tag);
        return tag;
    }
}

package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModTileEntities;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;

public class SculkCatalystTileEntity extends TileEntity implements ITickableTileEntity {
    public static final int LISTENER_RANGE = 8;
    private final SculkSpreader sculkSpreader = SculkSpreader.createLevelSpreader();

    public SculkCatalystTileEntity() {
        super(ModTileEntities.SCULK_CATALYST.get());
    }

    @Override
    public void tick() {
        if (this.level != null && !this.level.isClientSide) {
            this.sculkSpreader.updateCursors(this.level, this.worldPosition, this.level.random, true);
        }
    }

    public void onEntityDieNearby(ServerWorld level, BlockPos deathPos, int xp) {
        if (xp > 0) {
            this.sculkSpreader.addCursors(deathPos, xp);
            SculkCatalystBlock.bloom(level, this.worldPosition, this.getBlockState(), level.random);
            this.setChanged();
        }
    }

    public SculkSpreader getSculkSpreader() {
        return sculkSpreader;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.sculkSpreader.load(tag);
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        this.sculkSpreader.save(tag);
        return tag;
    }
}

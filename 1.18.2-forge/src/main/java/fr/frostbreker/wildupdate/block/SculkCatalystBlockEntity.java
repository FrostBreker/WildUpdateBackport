package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlockEntities;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SculkCatalystBlockEntity extends BlockEntity {
    public static final int LISTENER_RANGE = 8;
    private final SculkSpreader sculkSpreader = SculkSpreader.createLevelSpreader();

    public SculkCatalystBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SCULK_CATALYST.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SculkCatalystBlockEntity be) {
        be.sculkSpreader.updateCursors(level, pos, level.getRandom(), true);
    }

    public void onEntityDieNearby(ServerLevel level, BlockPos deathPos, int xp) {
        if (xp > 0) {
            this.sculkSpreader.addCursors(deathPos, xp);
            SculkCatalystBlock.bloom(level, this.worldPosition, this.getBlockState(), level.getRandom());
            this.setChanged();
        }
    }

    public SculkSpreader getSculkSpreader() {
        return sculkSpreader;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.sculkSpreader.load(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.sculkSpreader.save(tag);
    }
}

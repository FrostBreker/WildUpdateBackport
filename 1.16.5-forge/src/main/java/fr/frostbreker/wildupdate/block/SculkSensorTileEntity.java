package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.GameEventListener;
import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.init.ModTileEntities;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tags.BlockTags;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;

public class SculkSensorTileEntity extends TileEntity implements GameEventListener {
    public static final int LISTENER_RANGE = 8;
    private int lastVibrationFrequency;
    private boolean registered = false;
    private boolean vibrationOnItsWay;

    public SculkSensorTileEntity() {
        super(ModTileEntities.SCULK_SENSOR.get());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerWorld && !this.registered) {
            GameEventDispatcher.register((ServerWorld) this.level, this);
            this.registered = true;
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level instanceof ServerWorld && this.registered) {
            GameEventDispatcher.unregister((ServerWorld) this.level, this);
            this.registered = false;
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (this.level instanceof ServerWorld && this.registered) {
            GameEventDispatcher.unregister((ServerWorld) this.level, this);
            this.registered = false;
        }
    }

    @Override
    public BlockPos getListenerPos() {
        return this.worldPosition;
    }

    @Override
    public int getListenerRadius() {
        return LISTENER_RANGE;
    }

    @Override
    public boolean handleGameEvent(ServerWorld world, WildGameEvent event, BlockPos sourcePos, @Nullable Entity source, @Nullable BlockState affectedState) {
        if (this.vibrationOnItsWay || this.isRemoved() || event.getVibrationFrequency() <= 0
                || !SculkSensorBlock.canActivate(this.getBlockState())) {
            return false;
        }
        boolean own = sourcePos.equals(this.worldPosition);
        if (own && (event == WildGameEvents.BLOCK_DESTROY || event == WildGameEvents.BLOCK_PLACE)
                || Vibrations.isOccluded(world, sourcePos, this.worldPosition)) {
            return false;
        }
        // Centre to centre, as in 1.19: the signal weakens with the distance.
        double distance = Math.sqrt(Vibrations.distanceSqr(sourcePos, this.worldPosition));
        int power = Math.max(1, 15 - MathHelper.floor(distance / LISTENER_RANGE * 15.0D));
        this.vibrationOnItsWay = true;
        Vibrations.travel(world, sourcePos, this.worldPosition, null, () -> {
            this.vibrationOnItsWay = false;
            if (!this.isRemoved() && SculkSensorBlock.canActivate(this.getBlockState())) {
                this.setLastVibrationFrequency(event.getVibrationFrequency());
                SculkSensorBlock.activate(source, world, this.worldPosition, this.getBlockState(), power);
            }
        });
        return true;
    }

    /** Whether a sensor could have heard something here. */
    public static boolean isAnyNear(ServerWorld level, BlockPos pos) {
        int r = LISTENER_RANGE;
        for (int cx = pos.getX() - r >> 4; cx <= pos.getX() + r >> 4; cx++) {
            for (int cz = pos.getZ() - r >> 4; cz <= pos.getZ() + r >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                for (TileEntity te : level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (te instanceof SculkSensorTileEntity && Vibrations.distanceSqr(te.getBlockPos(), pos) <= r * r) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void setLastVibrationFrequency(int frequency) {
        this.lastVibrationFrequency = frequency;
        this.setChanged();
    }

    public int getLastVibrationFrequency() {
        return this.lastVibrationFrequency;
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.lastVibrationFrequency = tag.getInt("last_vibration_frequency");
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putInt("last_vibration_frequency", this.lastVibrationFrequency);
        return tag;
    }
}

package fr.frostbreker.wildupdate.block;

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
        if (event.getVibrationFrequency() <= 0) {
            return false;
        }
        BlockState state = this.getBlockState();
        if (state.getValue(SculkSensorBlock.PHASE) != SculkSensorBlock.Phase.INACTIVE) {
            return false;
        }
        if (source != null && source.isSteppingCarefully() && WildGameEvents.IGNORE_VIBRATIONS_SNEAKING.contains(event)) {
            return false;
        }
        if (isOccludedByWool(world, sourcePos, this.worldPosition)) {
            return false;
        }
        // 1.19 #dampens_vibrations: placing or breaking wool or a carpet makes no vibration.
        if (affectedState != null && (affectedState.is(BlockTags.WOOL) || affectedState.is(BlockTags.CARPETS))) {
            return false;
        }

        // Centre to centre, as in 1.19 (1.16.5 BlockPos.distSqr measures from a corner and gives 12 instead of 14 at 1 block).
        double dist = Math.sqrt(Vector3d.atCenterOf(sourcePos).distanceToSqr(Vector3d.atCenterOf(this.worldPosition)));
        int power = Math.max(1, 15 - MathHelper.floor((dist / (double) LISTENER_RANGE) * 15.0D));
        this.lastVibrationFrequency = event.getVibrationFrequency();
        this.setChanged();
        SculkSensorBlock.activate(source, world, this.worldPosition, state, power);

        // Notify nearby Sculk Shriekers (vanilla 1.19: sensor -> shrieker chain)
        ServerPlayerEntity player = SculkShriekerTileEntity.tryGetPlayer(source);
        if (player != null) {
            int r = SculkShriekerTileEntity.LISTENER_RANGE;
            for (BlockPos check : BlockPos.betweenClosed(
                    this.worldPosition.offset(-r, -r, -r),
                    this.worldPosition.offset(r, r, r))) {
                if (check.distSqr(this.worldPosition) <= r * r) {
                    TileEntity te = world.getBlockEntity(check);
                    if (te instanceof SculkShriekerTileEntity && !isOccludedByWool(world, this.worldPosition, check)) {
                        ((SculkShriekerTileEntity) te).tryShriek(world, player);
                    }
                }
            }
        }
        return true;
    }

    public static boolean isOccludedByWool(ServerWorld world, BlockPos from, BlockPos to) {
        Vector3d start = Vector3d.atCenterOf(from);
        Vector3d end = Vector3d.atCenterOf(to);
        int steps = Math.max(1, (int) Math.ceil(start.distanceTo(end) * 2.0D));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / (double) steps;
            BlockPos sample = new BlockPos(
                    MathHelper.lerp(t, start.x, end.x),
                    MathHelper.lerp(t, start.y, end.y),
                    MathHelper.lerp(t, start.z, end.z)
            );
            if (!sample.equals(from) && !sample.equals(to)) {
                if (world.getBlockState(sample).is(BlockTags.WOOL)) {
                    return true;
                }
            }
        }
        return false;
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

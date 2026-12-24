package fr.frostbreker.wildupdate.tileentity;

import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.GameEventListener;
import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.block.BlockSculkSensor;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;

public class TileSculkSensor extends TileSculk implements GameEventListener {
    public static final int LISTENER_RANGE = 8;

    private static final Set<TileSculkSensor> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    private int power;
    private int lastFrequency;
    private boolean registered;
    private boolean vibrationOnItsWay;

    @Override
    public void onLoad() {
        if (this.world instanceof WorldServer && !this.registered) {
            GameEventDispatcher.register((WorldServer) this.world, this);
            this.registered = true;
            LOADED.add(this);
        }
    }

    private void unregister() {
        if (this.world instanceof WorldServer && this.registered) {
            GameEventDispatcher.unregister((WorldServer) this.world, this);
            this.registered = false;
            LOADED.remove(this);
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        this.unregister();
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        this.unregister();
    }

    @Override
    public BlockPos getListenerPos() {
        return this.pos;
    }

    @Override
    public int getListenerRadius() {
        return LISTENER_RANGE;
    }

    private boolean canActivate() {
        return !this.isInvalid() && BlockSculkSensor.canActivate(this.state());
    }

    @Override
    public boolean handleGameEvent(WorldServer world, WildGameEvent event, BlockPos source, @Nullable Entity cause, @Nullable IBlockState affected) {
        if (this.vibrationOnItsWay || event.getVibrationFrequency() <= 0 || !this.canActivate()) {
            return false;
        }
        boolean own = source.equals(this.pos);
        if (own && (event == WildGameEvents.BLOCK_DESTROY || event == WildGameEvents.BLOCK_PLACE) || Vibrations.isOccluded(world, source, this.pos)) {
            return false;
        }
        // The signal weakens with the distance.
        int strength = Math.max(1, 15 - MathHelper.floor(Math.sqrt(source.distanceSq(this.pos)) / LISTENER_RANGE * 15.0D));
        this.vibrationOnItsWay = true;
        Vibrations.travel(world, source, this.pos, null, () -> {
            this.vibrationOnItsWay = false;
            if (this.canActivate()) {
                this.activate(cause, event.getVibrationFrequency(), strength);
            }
        });
        return true;
    }

    public void activate(@Nullable Entity cause, int frequency, int strength) {
        this.lastFrequency = frequency;
        this.power = strength;
        this.markDirty();
        BlockSculkSensor.activate(cause, this.world, this.pos, this.state());
    }

    public static List<TileSculkSensor> sensorsOf(WorldServer world) {
        List<TileSculkSensor> sensors = new ArrayList<>();
        for (TileSculkSensor sensor : LOADED) {
            if (sensor.world == world) {
                sensors.add(sensor);
            }
        }
        return sensors;
    }

    /** Whether a sensor could have heard something here. */
    public static boolean isAnyNear(WorldServer world, BlockPos pos) {
        return sensorsOf(world).stream().anyMatch(sensor -> sensor.pos.distanceSq(pos) <= LISTENER_RANGE * LISTENER_RANGE);
    }

    public int getPower() {
        return this.power;
    }

    public int getLastFrequency() {
        return this.lastFrequency;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.power = tag.getInteger("Power");
        this.lastFrequency = tag.getInteger("Freq");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Power", this.power);
        tag.setInteger("Freq", this.lastFrequency);
        return tag;
    }
}

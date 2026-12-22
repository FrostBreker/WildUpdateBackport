package fr.frostbreker.wildupdate.block;

import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.GameEventListener;
import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;

public class TileEntitySculkSensor extends TileEntity implements GameEventListener {
    private int power;
    private int lastFrequency;
    private boolean registered = false;

    @Override
    public void onLoad() {
        if (this.world instanceof WorldServer && !this.registered) {
            GameEventDispatcher.register((WorldServer) this.world, this);
            this.registered = true;
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (this.world instanceof WorldServer && this.registered) {
            GameEventDispatcher.unregister((WorldServer) this.world, this);
            this.registered = false;
        }
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (this.world instanceof WorldServer && this.registered) {
            GameEventDispatcher.unregister((WorldServer) this.world, this);
            this.registered = false;
        }
    }

    /** Keeps the tile entity (power, frequency) when only the ACTIVE property changes. */
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public BlockPos getListenerPos() {
        return this.pos;
    }

    @Override
    public int getListenerRadius() {
        return 8;
    }

    @Override
    public boolean handleGameEvent(WorldServer world, WildGameEvent event, BlockPos sourcePos, @Nullable Entity source, @Nullable IBlockState affectedState) {
        if (event.getVibrationFrequency() <= 0) return false;
        IBlockState state = world.getBlockState(this.pos);
        if (!(state.getBlock() instanceof BlockSculkSensor) || state.getValue(BlockSculkSensor.ACTIVE)) return false;
        if (source != null && source.isSneaking() && WildGameEvents.IGNORE_VIBRATIONS_SNEAKING.contains(event)) return false;
        // Placing or breaking wool and carpets makes no vibration.
        if (affectedState != null && (affectedState.getBlock() == Blocks.WOOL || affectedState.getBlock() == Blocks.CARPET)) return false;
        if (isOccludedByWool(world, sourcePos, this.pos)) return false;

        double dist = Math.sqrt(sourcePos.distanceSq(this.pos));
        this.power = Math.max(1, 15 - MathHelper.floor((dist / 8.0D) * 15.0D));
        this.lastFrequency = event.getVibrationFrequency();
        this.markDirty();
        BlockSculkSensor.activate(world, this.pos, state);

        if (source instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) source;
            for (BlockPos p : BlockPos.getAllInBox(this.pos.add(-8, -8, -8), this.pos.add(8, 8, 8))) {
                if (p.distanceSq(this.pos) <= 64.0D && world.getBlockState(p).getBlock() instanceof BlockSculkShrieker
                        && !isOccludedByWool(world, this.pos, p)) {
                    BlockSculkShrieker.tryShriek(world, p, player);
                }
            }
        }
        return true;
    }

    public static boolean isOccludedByWool(WorldServer world, BlockPos from, BlockPos to) {
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(from.distanceSq(to)) * 2.0D));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / (double) steps;
            BlockPos sample = new BlockPos(
                    from.getX() + 0.5D + (to.getX() - from.getX()) * t,
                    from.getY() + 0.5D + (to.getY() - from.getY()) * t,
                    from.getZ() + 0.5D + (to.getZ() - from.getZ()) * t
            );
            if (!sample.equals(from) && !sample.equals(to) && world.getBlockState(sample).getBlock() == Blocks.WOOL) {
                return true;
            }
        }
        return false;
    }

    public int getPower() {
        return power;
    }

    public int getLastFrequency() {
        return lastFrequency;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("Power", this.power);
        compound.setInteger("Freq", this.lastFrequency);
        return compound;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        this.power = compound.getInteger("Power");
        this.lastFrequency = compound.getInteger("Freq");
    }
}

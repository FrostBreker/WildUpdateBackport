package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.block.SculkSensorTileEntity;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.block.SculkShriekerTileEntity;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import fr.frostbreker.wildupdate.network.VibrationPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The vibrations of 1.19, which 1.16.5 does not have at all. A game event reaches the sculk sensors within 8 blocks,
 * the wardens and the allays within 16 blocks. It travels one block per tick; wool in the way stops it.
 */
public final class Vibrations {
    private static final int WARDEN_RANGE = 16;
    private static final int ALLAY_RANGE = 16;
    private static final List<Pending> PENDING = new ArrayList<>();

    private static final class Pending {
        private final ServerWorld level;
        private final long due;
        private final Runnable arrival;

        private Pending(ServerWorld level, long due, Runnable arrival) {
            this.level = level;
            this.due = due;
            this.arrival = arrival;
        }
    }

    private Vibrations() {
    }

    /** Something happened; state is the block it happened to, if any. */
    public static void post(ServerWorld level, WildGameEvent event, BlockPos pos, @Nullable Entity cause, @Nullable BlockState state) {
        // Entities also mount in a chunk that is still being made or loaded: asking the world for a block there would freeze the game.
        if (level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
            return;
        }
        if (event.getVibrationFrequency() > 0) {
            if (cause != null && (cause.isSpectator() || cause instanceof WardenEntity || isWool(cause)) || state != null && isWool(state)) {
                return;
            }
            if (cause != null && cause.isSteppingCarefully() && WildGameEvents.IGNORE_VIBRATIONS_SNEAKING.contains(event)) {
                rewardSilence(level, pos, cause);
                return;
            }
        }
        GameEventDispatcher.post(level, event, pos, cause, state);
        if (event.getVibrationFrequency() > 0) {
            wardensHear(level, pos, cause);
        }
        if (event == WildGameEvents.NOTE_BLOCK_PLAY) {
            allaysHear(level, pos);
        }
    }

    /** "Sneak 100": a sound that a sensor or a warden would have heard without sneaking. */
    public static void rewardSilence(ServerWorld level, BlockPos pos, Entity cause) {
        if (!(cause instanceof ServerPlayerEntity) || cause.isSpectator()) {
            return;
        }
        if (!wardensNear(level, pos, cause).isEmpty() || SculkSensorTileEntity.isAnyNear(level, pos)) {
            ModCriteriaTriggers.AVOID_VIBRATION.trigger((ServerPlayerEntity) cause);
        }
    }

    private static boolean isWool(BlockState state) {
        return state.is(BlockTags.WOOL) || state.is(BlockTags.CARPETS);
    }

    private static boolean isWool(Entity entity) {
        return entity instanceof ItemEntity
                && (((ItemEntity) entity).getItem().getItem().is(ItemTags.WOOL) || ((ItemEntity) entity).getItem().getItem().is(ItemTags.CARPETS));
    }

    private static void allaysHear(ServerWorld level, BlockPos pos) {
        for (AllayEntity allay : level.getEntitiesOfClass(AllayEntity.class, new AxisAlignedBB(pos).inflate(ALLAY_RANGE + 1),
                allay -> !allay.isNoAi() && allay.canHearNoteblock(pos) && ear(allay).closerThan(pos, ALLAY_RANGE))) {
            if (!isOccluded(level, pos, ear(allay))) {
                travel(level, pos, ear(allay), allay, () -> allay.hearNoteblock(pos));
            }
        }
    }

    /** A sculk sensor starts to click: wardens hear it, and shriekers answer when a player is behind it. */
    public static void onSensorClick(ServerWorld level, BlockPos pos, @Nullable Entity cause) {
        wardensHear(level, pos, cause);
        ServerPlayerEntity player = SculkShriekerTileEntity.tryGetPlayer(cause);
        if (player == null) {
            return;
        }
        int r = SculkShriekerTileEntity.LISTENER_RANGE;
        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (distanceSqr(check, pos) > r * r) {
                continue;
            }
            TileEntity shrieker = level.getBlockEntity(check);
            if (!(shrieker instanceof SculkShriekerTileEntity) || shrieker.getBlockState().getValue(SculkShriekerBlock.SHRIEKING)
                    || isOccluded(level, pos, check)) {
                continue;
            }
            BlockPos target = check.immutable();
            travel(level, pos, target, null, () -> {
                TileEntity te = level.getBlockEntity(target);
                if (te instanceof SculkShriekerTileEntity) {
                    ((SculkShriekerTileEntity) te).tryShriek(level, player);
                }
            });
        }
    }

    /** Every warden in range whose way to the vibration is free of wool. */
    public static void wardensHear(ServerWorld level, BlockPos pos, @Nullable Entity cause) {
        Entity owner = cause instanceof ProjectileEntity ? ((ProjectileEntity) cause).getOwner() : null;
        for (WardenEntity warden : wardensNear(level, pos, cause)) {
            if (warden.canHear(cause) && !isOccluded(level, pos, ear(warden))) {
                warden.setVibrationOnItsWay(true);
                travel(level, pos, ear(warden), warden, () -> {
                    warden.setVibrationOnItsWay(false);
                    warden.onVibrationHeard(pos, cause, owner);
                });
            }
        }
    }

    private static List<WardenEntity> wardensNear(ServerWorld level, BlockPos pos, @Nullable Entity cause) {
        return level.getEntitiesOfClass(WardenEntity.class, new AxisAlignedBB(pos).inflate(WARDEN_RANGE + 2),
                warden -> warden != cause && ear(warden).closerThan(pos, WARDEN_RANGE));
    }

    private static BlockPos ear(Entity entity) {
        return new BlockPos(entity.getEyePosition(1.0F));
    }

    /** Runs the arrival once the vibration has covered the distance, and shows it to the players around. */
    public static void travel(ServerWorld level, BlockPos from, BlockPos to, @Nullable Entity listener, Runnable arrival) {
        int ticks = MathHelper.floor(Math.sqrt(distanceSqr(from, to)));
        WildNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        from.getX() + 0.5D, from.getY() + 0.5D, from.getZ() + 0.5D, 32.0D, level.dimension())),
                new VibrationPacket(from, to, listener == null ? -1 : listener.getId(), ticks));
        PENDING.add(new Pending(level, level.getGameTime() + Math.max(1, ticks), arrival));
    }

    /** Between the centres: 1.16.5's BlockPos.distSqr measures from a corner. */
    public static double distanceSqr(BlockPos a, BlockPos b) {
        return a.distSqr(b.getX(), b.getY(), b.getZ(), false);
    }

    public static void tick(ServerWorld level) {
        if (PENDING.isEmpty()) {
            return;
        }
        List<Runnable> arrived = new ArrayList<>();
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending pending = it.next();
            if (pending.level == level && pending.due <= level.getGameTime()) {
                it.remove();
                arrived.add(pending.arrival);
            }
        }
        arrived.forEach(Runnable::run);
    }

    public static void clear() {
        PENDING.clear();
    }

    /** Wool between the two blocks; one free line out of six is enough, so a wall behind the source does not count. */
    public static boolean isOccluded(ServerWorld level, BlockPos from, BlockPos to) {
        Vector3d end = Vector3d.atCenterOf(to);
        for (Direction side : Direction.values()) {
            Vector3d start = Vector3d.atCenterOf(from).add(side.getStepX() * 1.0E-5D, side.getStepY() * 1.0E-5D, side.getStepZ() * 1.0E-5D);
            if (!isWoolInLine(level, start, end)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isWoolInLine(IBlockReader level, Vector3d start, Vector3d end) {
        Boolean hit = IBlockReader.traverseBlocks(
                new net.minecraft.util.math.RayTraceContext(start, end, net.minecraft.util.math.RayTraceContext.BlockMode.COLLIDER,
                        net.minecraft.util.math.RayTraceContext.FluidMode.NONE, null),
                (context, pos) -> level.getBlockState(pos).is(BlockTags.WOOL) ? Boolean.TRUE : null,
                context -> Boolean.FALSE);
        return hit;
    }
}

package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.block.SculkShriekerBlockEntity;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import fr.frostbreker.wildupdate.init.ModBlockEntities;
import fr.frostbreker.wildupdate.init.ModGameEvents;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.GameEventTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipBlockStateContext;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationPath;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;

/**
 * The 1.19 listeners that do not exist in 1.18.2: the warden (every vibration within 16 blocks) and the sculk shrieker
 * (a sculk sensor that clicks within 8 blocks). A vibration travels one block per tick and wool stops it.
 */
public final class Vibrations {
    private static final int WARDEN_RANGE = 16;
    private static final int ALLAY_RANGE = 16;

    /** What made the vibration that a sculk sensor is receiving now; set around the sensor's signal by a mixin. */
    @Nullable
    private static Entity sensorCause;

    private static final List<Pending> PENDING = new ArrayList<>();

    private record Pending(ServerLevel level, long due, Runnable arrival) {
    }

    private Vibrations() {
    }

    public static void setSensorCause(@Nullable Entity cause) {
        sensorCause = cause;
    }

    /** A game event, after the wool rules. */
    public static void onGameEvent(ServerLevel level, GameEvent event, @Nullable Entity cause, BlockPos pos) {
        if (!event.is(GameEventTags.VIBRATIONS) || event == GameEvent.FLAP) {
            return;
        }
        boolean silent = cause != null && cause.isSteppingCarefully() && event.is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING);
        if (silent) {
            if (cause instanceof ServerPlayer player && !player.isSpectator() && !wardensNear(level, pos, cause).isEmpty()) {
                ModCriteriaTriggers.AVOID_VIBRATION.trigger(player);
            }
            return;
        }
        wardensHear(level, pos, cause);
        if (event == ModGameEvents.NOTE_BLOCK_PLAY) {
            allaysHear(level, pos);
        }
    }

    private static void allaysHear(ServerLevel level, BlockPos pos) {
        for (AllayEntity allay : level.getEntitiesOfClass(AllayEntity.class, new AABB(pos).inflate(ALLAY_RANGE + 1),
                allay -> !allay.isNoAi() && allay.canHearNoteblock(pos) && new BlockPos(allay.getEyePosition()).closerThan(pos, ALLAY_RANGE))) {
            BlockPos ear = new BlockPos(allay.getEyePosition());
            if (!isOccluded(level, pos, ear)) {
                travel(level, pos, ear, new EntityPositionSource(allay.getId()), () -> allay.hearNoteblock(pos));
            }
        }
    }

    /** A sculk sensor starts to click: wardens hear it, and shriekers answer when a player is behind it. */
    public static void onSensorClick(ServerLevel level, BlockPos pos) {
        onSensorClick(level, pos, sensorCause);
    }

    public static void onSensorClick(ServerLevel level, BlockPos pos, @Nullable Entity cause) {
        wardensHear(level, pos, cause);
        ServerPlayer player = SculkShriekerBlockEntity.tryGetPlayer(cause);
        if (player == null) {
            return;
        }
        int r = SculkShriekerBlockEntity.LISTENER_RANGE;
        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (check.distSqr(pos) > r * r) {
                continue;
            }
            SculkShriekerBlockEntity shrieker = level.getBlockEntity(check, ModBlockEntities.SCULK_SHRIEKER.get()).orElse(null);
            if (shrieker == null || shrieker.getBlockState().getValue(SculkShriekerBlock.SHRIEKING) || isOccluded(level, pos, check)) {
                continue;
            }
            BlockPos target = check.immutable();
            travel(level, pos, target, new BlockPositionSource(target), () ->
                    level.getBlockEntity(target, ModBlockEntities.SCULK_SHRIEKER.get()).ifPresent(be -> be.tryShriek(level, player)));
        }
    }

    /** Every warden in range whose way to the vibration is free of wool. */
    public static void wardensHear(ServerLevel level, BlockPos pos, @Nullable Entity cause) {
        if (cause != null && (cause.isSpectator() || cause.occludesVibrations())) {
            return;
        }
        Entity owner = cause instanceof Projectile projectile ? projectile.getOwner() : null;
        for (WardenEntity warden : wardensNear(level, pos, cause)) {
            if (warden.canHear(cause) && !isOccluded(level, pos, new BlockPos(warden.getEyePosition()))) {
                warden.setVibrationOnItsWay(true);
                travel(level, pos, new BlockPos(warden.getEyePosition()), new EntityPositionSource(warden.getId()), () -> {
                    warden.setVibrationOnItsWay(false);
                    warden.onVibrationHeard(pos, cause, owner);
                });
            }
        }
    }

    private static List<WardenEntity> wardensNear(ServerLevel level, BlockPos pos, @Nullable Entity cause) {
        return level.getEntitiesOfClass(WardenEntity.class, new AABB(pos).inflate(WARDEN_RANGE + 2),
                warden -> warden != cause && new BlockPos(warden.getEyePosition()).closerThan(pos, WARDEN_RANGE));
    }

    private static void travel(ServerLevel level, BlockPos from, BlockPos to, PositionSource source, Runnable arrival) {
        int ticks = Mth.floor(Math.sqrt(from.distSqr(to)));
        level.sendVibrationParticle(new VibrationPath(from, source, ticks));
        PENDING.add(new Pending(level, level.getGameTime() + Math.max(1, ticks), arrival));
    }

    public static void tick(ServerLevel level) {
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
        sensorCause = null;
    }

    /** Wool between the two blocks; one free line out of six is enough, so a wall behind the source does not count. */
    public static boolean isOccluded(ServerLevel level, BlockPos from, BlockPos to) {
        Vec3 end = Vec3.atCenterOf(to);
        for (Direction side : Direction.values()) {
            Vec3 start = Vec3.atCenterOf(from).add(side.getStepX() * 1.0E-5D, side.getStepY() * 1.0E-5D, side.getStepZ() * 1.0E-5D);
            if (level.isBlockInLine(new ClipBlockStateContext(start, end, state -> state.is(BlockTags.OCCLUDES_VIBRATION_SIGNALS)))
                    .getType() != HitResult.Type.BLOCK) {
                return false;
            }
        }
        return true;
    }

    /** Whether the chunk is there for good. Asked from another thread, the answer is no. */
    public static boolean isReady(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    public static boolean isDampened(ServerLevel level, GameEvent event, BlockPos pos) {
        boolean movement = event == GameEvent.STEP || event == GameEvent.HIT_GROUND;
        return level.getBlockState(pos).is(ModTags.Blocks.DAMPENS_VIBRATIONS)
                || movement && level.getBlockState(pos.below()).is(ModTags.Blocks.DAMPENS_VIBRATIONS);
    }
}

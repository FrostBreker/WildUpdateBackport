package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.advancement.WildAdvancements;
import fr.frostbreker.wildupdate.block.BlockSculkShrieker;
import fr.frostbreker.wildupdate.entity.EntityAllay;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.tileentity.TileSculkSensor;
import fr.frostbreker.wildupdate.tileentity.TileSculkShrieker;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityLlamaSpit;
import net.minecraft.entity.projectile.EntityShulkerBullet;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

/**
 * The vibrations of 1.19, which 1.12 does not have at all. A game event reaches the sculk sensors within 8 blocks,
 * the wardens and the allays within 16 blocks. It travels one block per tick; wool in the way stops it.
 */
public final class Vibrations {
    private static final int WARDEN_RANGE = 16;
    private static final int ALLAY_RANGE = 16;
    private static final List<Pending> PENDING = new ArrayList<>();

    private static final class Pending {
        private final WorldServer world;
        private final long due;
        private final Runnable arrival;

        private Pending(WorldServer world, long due, Runnable arrival) {
            this.world = world;
            this.due = due;
            this.arrival = arrival;
        }
    }

    private Vibrations() {
    }

    /** Something happened; state is the block it happened to, if any. */
    public static void post(WorldServer world, WildGameEvent event, BlockPos pos, @Nullable Entity cause, @Nullable IBlockState state) {
        if (event.getVibrationFrequency() > 0) {
            if (cause != null && (isSpectator(cause) || cause instanceof EntityWarden || isWool(cause)) || state != null && isWool(state.getBlock())) {
                return;
            }
            if (cause != null && cause.isSneaking() && WildGameEvents.IGNORE_VIBRATIONS_SNEAKING.contains(event)) {
                rewardSilence(world, pos, cause);
                return;
            }
        }
        GameEventDispatcher.post(world, event, pos, cause, state);
        if (event.getVibrationFrequency() > 0) {
            wardensHear(world, pos, cause);
        }
        if (event == WildGameEvents.NOTE_BLOCK_PLAY) {
            allaysHear(world, pos);
        }
    }

    private static boolean isSpectator(Entity entity) {
        return entity instanceof EntityPlayer && ((EntityPlayer) entity).isSpectator();
    }

    /** "Sneak 100": a sound that a sensor or a warden would have heard without sneaking. */
    public static void rewardSilence(WorldServer world, BlockPos pos, Entity cause) {
        if (cause instanceof EntityPlayerMP && !isSpectator(cause)
                && (!wardensNear(world, pos, cause).isEmpty() || TileSculkSensor.isAnyNear(world, pos))) {
            WildAdvancements.AVOID_VIBRATION.trigger((EntityPlayerMP) cause);
        }
    }

    private static boolean isWool(Block block) {
        return block == Blocks.WOOL || block == Blocks.CARPET;
    }

    private static boolean isWool(Entity entity) {
        return entity instanceof EntityItem && isWool(Block.getBlockFromItem(((EntityItem) entity).getItem().getItem()));
    }

    /** Who shot the projectile, or null; 1.12 has no common class for them. */
    @Nullable
    public static Entity ownerOf(@Nullable Entity projectile) {
        if (projectile instanceof EntityArrow) {
            return ((EntityArrow) projectile).shootingEntity;
        }
        if (projectile instanceof EntityThrowable) {
            return ((EntityThrowable) projectile).getThrower();
        }
        if (projectile instanceof EntityFireball) {
            return ((EntityFireball) projectile).shootingEntity;
        }
        if (projectile instanceof EntityFishHook) {
            return ((EntityFishHook) projectile).getAngler();
        }
        return projectile instanceof EntityLlamaSpit ? ((EntityLlamaSpit) projectile).owner : null;
    }

    public static boolean isProjectile(Entity entity) {
        return entity instanceof EntityArrow || entity instanceof EntityThrowable || entity instanceof EntityFireball
                || entity instanceof EntityFishHook || entity instanceof EntityLlamaSpit || entity instanceof EntityShulkerBullet;
    }

    private static void allaysHear(WorldServer world, BlockPos pos) {
        for (EntityAllay allay : world.getEntitiesWithinAABB(EntityAllay.class, new AxisAlignedBB(pos).grow(ALLAY_RANGE + 1),
                allay -> !allay.isAIDisabled() && allay.canHearNoteblock(pos) && isInRange(allay, pos, ALLAY_RANGE))) {
            if (!isOccluded(world, pos, ear(allay))) {
                travel(world, pos, ear(allay), allay, () -> allay.hearNoteblock(pos));
            }
        }
    }

    /** A sculk sensor starts to click: wardens hear it, and shriekers answer when a player is behind it. */
    public static void onSensorClick(WorldServer world, BlockPos pos, @Nullable Entity cause) {
        wardensHear(world, pos, cause);
        EntityPlayerMP player = TileSculkShrieker.tryGetPlayer(cause);
        if (player == null) {
            return;
        }
        int r = TileSculkShrieker.LISTENER_RANGE;
        for (BlockPos check : BlockPos.getAllInBoxMutable(pos.add(-r, -r, -r), pos.add(r, r, r))) {
            if (check.distanceSq(pos) > r * r || !world.isBlockLoaded(check)) {
                continue;
            }
            IBlockState state = world.getBlockState(check);
            if (!(state.getBlock() instanceof BlockSculkShrieker) || state.getValue(BlockSculkShrieker.SHRIEKING) || isOccluded(world, pos, check)) {
                continue;
            }
            BlockPos target = check.toImmutable();
            travel(world, pos, target, null, () -> {
                TileEntity tile = world.getTileEntity(target);
                if (tile instanceof TileSculkShrieker) {
                    ((TileSculkShrieker) tile).tryShriek(world, player);
                }
            });
        }
    }

    /** Every warden in range whose way to the vibration is free of wool. */
    public static void wardensHear(WorldServer world, BlockPos pos, @Nullable Entity cause) {
        Entity owner = ownerOf(cause);
        for (EntityWarden warden : wardensNear(world, pos, cause)) {
            if (warden.canHear(cause) && !isOccluded(world, pos, ear(warden))) {
                warden.setVibrationOnItsWay(true);
                travel(world, pos, ear(warden), warden, () -> {
                    warden.setVibrationOnItsWay(false);
                    warden.onVibrationHeard(pos, cause, owner);
                });
            }
        }
    }

    private static List<EntityWarden> wardensNear(WorldServer world, BlockPos pos, @Nullable Entity cause) {
        return world.getEntitiesWithinAABB(EntityWarden.class, new AxisAlignedBB(pos).grow(WARDEN_RANGE + 2),
                warden -> warden != cause && isInRange(warden, pos, WARDEN_RANGE));
    }

    private static boolean isInRange(Entity listener, BlockPos pos, int range) {
        return ear(listener).distanceSq(pos) < range * range;
    }

    private static BlockPos ear(Entity entity) {
        return new BlockPos(entity.getPositionEyes(1.0F));
    }

    /** Runs the arrival once the vibration has covered the distance, and shows it to the players around. */
    public static void travel(WorldServer world, BlockPos from, BlockPos to, @Nullable Entity listener, Runnable arrival) {
        int ticks = MathHelper.floor(Math.sqrt(from.distanceSq(to)));
        WildNetwork.sendAround(world, from, 32.0D, new WildNetwork.PacketVibration(from, to, listener == null ? -1 : listener.getEntityId(), ticks));
        PENDING.add(new Pending(world, world.getTotalWorldTime() + Math.max(1, ticks), arrival));
    }

    public static void tick(WorldServer world) {
        if (PENDING.isEmpty()) {
            return;
        }
        List<Runnable> arrived = new ArrayList<>();
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending pending = it.next();
            if (pending.world == world && pending.due <= world.getTotalWorldTime()) {
                it.remove();
                arrived.add(pending.arrival);
            }
        }
        arrived.forEach(Runnable::run);
    }

    public static void clear(WorldServer world) {
        PENDING.removeIf(pending -> pending.world == world);
    }

    /** Wool between the two blocks; one free line out of six is enough, so a wall behind the source does not count. */
    public static boolean isOccluded(WorldServer world, BlockPos from, BlockPos to) {
        Vec3d end = new Vec3d(to).add(0.5D, 0.5D, 0.5D);
        Vec3d start = new Vec3d(from).add(0.5D, 0.5D, 0.5D);
        for (EnumFacing side : EnumFacing.values()) {
            if (!isWoolInLine(world, start.add(side.getXOffset() * 1.0E-5D, side.getYOffset() * 1.0E-5D, side.getZOffset() * 1.0E-5D), end)) {
                return false;
            }
        }
        return true;
    }

    /** Walks through every block that the line crosses. */
    private static boolean isWoolInLine(WorldServer world, Vec3d start, Vec3d end) {
        double[] from = {start.x, start.y, start.z};
        double[] way = {end.x - start.x, end.y - start.y, end.z - start.z};
        int[] cell = new int[3];
        int[] last = {MathHelper.floor(end.x), MathHelper.floor(end.y), MathHelper.floor(end.z)};
        double[] next = new double[3];
        for (int i = 0; i < 3; i++) {
            cell[i] = MathHelper.floor(from[i]);
            next[i] = way[i] == 0.0D ? Double.MAX_VALUE : ((way[i] > 0.0D ? cell[i] + 1 : cell[i]) - from[i]) / way[i];
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (true) {
            pos.setPos(cell[0], cell[1], cell[2]);
            if (world.getBlockState(pos).getBlock() == Blocks.WOOL) {
                return true;
            }
            int axis = next[0] < next[1] ? next[0] < next[2] ? 0 : 2 : next[1] < next[2] ? 1 : 2;
            if (next[axis] > 1.0D || cell[0] == last[0] && cell[1] == last[1] && cell[2] == last[2]) {
                return false;
            }
            cell[axis] += way[axis] > 0.0D ? 1 : -1;
            next[axis] += 1.0D / Math.abs(way[axis]);
        }
    }
}

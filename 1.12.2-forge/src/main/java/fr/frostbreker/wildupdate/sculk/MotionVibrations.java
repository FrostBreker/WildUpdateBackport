package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import fr.frostbreker.wildupdate.tileentity.TileSculkSensor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.passive.EntityFlying;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

/**
 * Steps, strokes, landings and splashes. 1.12 tells nobody about them, so this compares each entity with the tick before.
 * It only looks near something that can hear.
 */
public final class MotionVibrations {
    private static final double RANGE = 20.0D;

    private static final class Motion {
        private float nextStep;
        private float fallDistance;
        private boolean inWater;
        private long lastSeen;
    }

    private static final Map<Entity, Motion> MOTIONS = new WeakHashMap<>();

    private MotionVibrations() {
    }

    public static void tick(WorldServer world) {
        List<BlockPos> ears = new ArrayList<>();
        for (TileEntity tile : TileSculkSensor.sensorsOf(world)) {
            ears.add(tile.getPos());
        }
        for (Entity entity : world.loadedEntityList) {
            if (entity instanceof EntityWarden) {
                ears.add(new BlockPos(entity));
            }
        }
        if (ears.isEmpty()) {
            return;
        }
        // A vibration can add entities to the world.
        for (Entity entity : new ArrayList<>(world.loadedEntityList)) {
            if (!entity.isDead && !(entity instanceof EntityWarden) && isHeard(entity, ears)) {
                watch(world, entity);
            }
        }
    }

    private static boolean isHeard(Entity entity, List<BlockPos> ears) {
        for (BlockPos ear : ears) {
            if (entity.getDistanceSq(ear) < RANGE * RANGE) {
                return true;
            }
        }
        return false;
    }

    private static void watch(WorldServer world, Entity entity) {
        Motion motion = MOTIONS.computeIfAbsent(entity, e -> new Motion());
        long time = world.getTotalWorldTime();
        if (motion.lastSeen == time - 1L) {
            compare(world, entity, motion);
        } else {
            motion.nextStep = (int) entity.distanceWalkedOnStepModified + 1;
        }
        motion.lastSeen = time;
        motion.fallDistance = entity.fallDistance;
        motion.inWater = entity.isInWater();
    }

    private static void compare(WorldServer world, Entity entity, Motion motion) {
        if (motion.fallDistance > 0.0F && entity.fallDistance == 0.0F && entity.onGround && !entity.isInWater()) {
            post(world, WildGameEvents.HIT_GROUND, entity, ground(world, entity));
        }
        if (entity.isInWater() && !motion.inWater && !entity.isRiding()) {
            post(world, WildGameEvents.SPLASH, entity, null);
        }
        if (entity instanceof EntityLivingBase && entity.distanceWalkedOnStepModified > motion.nextStep) {
            IBlockState ground = ground(world, entity);
            if (entity.isInWater()) {
                motion.nextStep = (int) entity.distanceWalkedOnStepModified + 1;
                post(world, WildGameEvents.SWIM, entity, null);
            } else if (ground.getMaterial() != Material.AIR) {
                motion.nextStep = (int) entity.distanceWalkedOnStepModified + 1;
                post(world, WildGameEvents.STEP, entity, ground);
            }
        }
        if ((entity instanceof EntityFlying || entity instanceof EntityBat && !((EntityBat) entity).getIsBatHanging())
                && !entity.onGround && entity.ticksExisted % 10 == 0) {
            post(world, WildGameEvents.FLAP, entity, null);
        }
    }

    private static IBlockState ground(WorldServer world, Entity entity) {
        return world.getBlockState(new BlockPos(entity.posX, entity.posY - 0.2D, entity.posZ));
    }

    private static void post(WorldServer world, WildGameEvent event, Entity entity, @Nullable IBlockState state) {
        Vibrations.post(world, event, new BlockPos(entity.posX, entity.posY, entity.posZ), entity, state);
    }
}

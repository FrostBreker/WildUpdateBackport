package fr.frostbreker.wildupdate.sculk;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;

public final class WardenSpawnTracker {
    public static final int MAX_WARNING_LEVEL = 4;
    private static final double PLAYER_SEARCH_RADIUS = 16.0D;
    private static final double WARNING_CHECK_HALF = 24.0D;
    private static final int DECREASE_WARNING_LEVEL_EVERY_INTERVAL = 12000;
    private static final int WARNING_LEVEL_INCREASE_COOLDOWN = 200;

    private static final String TAG_TRACKER = "warden_spawn_tracker";
    private static final String TAG_TICKS = "ticks_since_last_warning";
    private static final String TAG_LEVEL = "warning_level";
    private static final String TAG_COOLDOWN = "cooldown_ticks";

    public static Predicate<LivingEntity> WARDEN_CHECK = e -> false;

    private WardenSpawnTracker() {
    }

    public static void tickPlayer(ServerPlayerEntity player) {
        CompoundNBT tag = getOrCreateTag(player);
        int ticks = tag.getInt(TAG_TICKS);
        int level = tag.getInt(TAG_LEVEL);
        int cooldown = tag.getInt(TAG_COOLDOWN);

        if (ticks >= DECREASE_WARNING_LEVEL_EVERY_INTERVAL) {
            if (level > 0) {
                level--;
            }
            ticks = 0;
        } else {
            ticks++;
        }

        if (cooldown > 0) {
            cooldown--;
        }

        tag.putInt(TAG_TICKS, ticks);
        tag.putInt(TAG_LEVEL, level);
        tag.putInt(TAG_COOLDOWN, cooldown);
    }

    public static OptionalInt tryWarn(ServerWorld level, BlockPos pos, ServerPlayerEntity triggerPlayer) {
        if (hasNearbyWarden(level, pos)) {
            return OptionalInt.empty();
        }

        List<ServerPlayerEntity> nearby = getNearbyPlayers(level, pos);
        if (!nearby.contains(triggerPlayer)) {
            nearby.add(triggerPlayer);
        }

        if (nearby.stream().anyMatch(WardenSpawnTracker::onCooldown)) {
            return OptionalInt.empty();
        }

        ServerPlayerEntity highest = nearby.stream()
                .max(Comparator.comparingInt(WardenSpawnTracker::getWarningLevel))
                .orElse(triggerPlayer);

        int newLevel = increaseWarningLevel(highest);
        CompoundNBT highestTag = getOrCreateTag(highest);
        for (ServerPlayerEntity other : nearby) {
            if (other != highest) {
                other.getPersistentData().put(TAG_TRACKER, highestTag.copy());
            }
        }
        return OptionalInt.of(newLevel);
    }

    public static boolean hasNearbyWarden(ServerWorld level, BlockPos pos) {
        AxisAlignedBB box = new AxisAlignedBB(pos).inflate(WARNING_CHECK_HALF);
        return !level.getEntitiesOfClass(LivingEntity.class, box, WARDEN_CHECK).isEmpty();
    }

    private static List<ServerPlayerEntity> getNearbyPlayers(ServerWorld level, BlockPos pos) {
        Vector3d center = Vector3d.atCenterOf(pos);
        return level.getPlayers(p -> !p.isSpectator() && p.position().closerThan(center, PLAYER_SEARCH_RADIUS) && p.isAlive());
    }

    public static boolean onCooldown(PlayerEntity player) {
        return getOrCreateTag(player).getInt(TAG_COOLDOWN) > 0;
    }

    public static int getWarningLevel(PlayerEntity player) {
        return getOrCreateTag(player).getInt(TAG_LEVEL);
    }

    public static void setWarningLevel(PlayerEntity player, int level) {
        CompoundNBT tag = getOrCreateTag(player);
        tag.putInt(TAG_LEVEL, MathHelper.clamp(level, 0, MAX_WARNING_LEVEL));
        tag.putInt(TAG_TICKS, 0);
    }

    public static void reset(PlayerEntity player) {
        CompoundNBT tag = getOrCreateTag(player);
        tag.putInt(TAG_LEVEL, 0);
        tag.putInt(TAG_TICKS, 0);
        tag.putInt(TAG_COOLDOWN, 0);
    }

    private static int increaseWarningLevel(PlayerEntity player) {
        CompoundNBT tag = getOrCreateTag(player);
        int level = tag.getInt(TAG_LEVEL);
        if (tag.getInt(TAG_COOLDOWN) <= 0) {
            tag.putInt(TAG_TICKS, 0);
            tag.putInt(TAG_COOLDOWN, WARNING_LEVEL_INCREASE_COOLDOWN);
            level = Math.min(MAX_WARNING_LEVEL, level + 1);
            tag.putInt(TAG_LEVEL, level);
        }
        return level;
    }

    public static void copyOnClone(PlayerEntity oldPlayer, PlayerEntity newPlayer) {
        CompoundNBT oldData = oldPlayer.getPersistentData();
        if (oldData.contains(TAG_TRACKER, 10)) {
            newPlayer.getPersistentData().put(TAG_TRACKER, oldData.getCompound(TAG_TRACKER).copy());
        }
    }

    private static CompoundNBT getOrCreateTag(PlayerEntity player) {
        CompoundNBT data = player.getPersistentData();
        if (!data.contains(TAG_TRACKER, 10)) {
            data.put(TAG_TRACKER, new CompoundNBT());
        }
        return data.getCompound(TAG_TRACKER);
    }
}

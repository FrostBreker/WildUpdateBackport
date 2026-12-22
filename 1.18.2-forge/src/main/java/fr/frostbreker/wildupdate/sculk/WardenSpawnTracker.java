package fr.frostbreker.wildupdate.sculk;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;

/**
 * Per-player WardenSpawnTracker (vanilla 1.19), persisted in player persistent NBT
 * and preserved across death (PlayerEvent.Clone).
 */
public final class WardenSpawnTracker {
    public static final int MAX_WARNING_LEVEL = 4;
    private static final double PLAYER_SEARCH_RADIUS = 16.0D;
    private static final int WARNING_CHECK_DIAMETER = 48;
    private static final int DECREASE_WARNING_LEVEL_EVERY_INTERVAL = 12000;
    private static final int WARNING_LEVEL_INCREASE_COOLDOWN = 200;

    private static final String TAG_TRACKER = "warden_spawn_tracker";
    private static final String TAG_TICKS = "ticks_since_last_warning";
    private static final String TAG_LEVEL = "warning_level";
    private static final String TAG_COOLDOWN = "cooldown_ticks";

    public static Predicate<LivingEntity> WARDEN_CHECK = e -> false;

    private WardenSpawnTracker() {
    }

    public static void tickPlayer(ServerPlayer player) {
        CompoundTag tag = getOrCreateTag(player);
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

    public static OptionalInt tryWarn(ServerLevel level, BlockPos pos, ServerPlayer triggerPlayer) {
        if (hasNearbyWarden(level, pos)) {
            return OptionalInt.empty();
        }

        List<ServerPlayer> nearby = getNearbyPlayers(level, pos);
        if (!nearby.contains(triggerPlayer)) {
            nearby.add(triggerPlayer);
        }

        if (nearby.stream().anyMatch(WardenSpawnTracker::onCooldown)) {
            return OptionalInt.empty();
        }

        ServerPlayer highest = nearby.stream()
                .max(Comparator.comparingInt(WardenSpawnTracker::getWarningLevel))
                .orElse(triggerPlayer);

        int newLevel = increaseWarningLevel(highest);
        CompoundTag highestTag = getOrCreateTag(highest);
        for (ServerPlayer other : nearby) {
            if (other != highest) {
                other.getPersistentData().put(TAG_TRACKER, highestTag.copy());
            }
        }
        return OptionalInt.of(newLevel);
    }

    public static boolean hasNearbyWarden(ServerLevel level, BlockPos pos) {
        AABB box = AABB.ofSize(Vec3.atCenterOf(pos), WARNING_CHECK_DIAMETER, WARNING_CHECK_DIAMETER, WARNING_CHECK_DIAMETER);
        return !level.getEntitiesOfClass(LivingEntity.class, box, WARDEN_CHECK).isEmpty();
    }

    private static List<ServerPlayer> getNearbyPlayers(ServerLevel level, BlockPos pos) {
        Vec3 center = Vec3.atCenterOf(pos);
        return level.getPlayers(p -> !p.isSpectator() && p.position().closerThan(center, PLAYER_SEARCH_RADIUS) && p.isAlive());
    }

    public static boolean onCooldown(Player player) {
        return getOrCreateTag(player).getInt(TAG_COOLDOWN) > 0;
    }

    public static int getWarningLevel(Player player) {
        return getOrCreateTag(player).getInt(TAG_LEVEL);
    }

    public static void setWarningLevel(Player player, int level) {
        CompoundTag tag = getOrCreateTag(player);
        tag.putInt(TAG_LEVEL, Mth.clamp(level, 0, MAX_WARNING_LEVEL));
        tag.putInt(TAG_TICKS, 0);
    }

    public static void reset(Player player) {
        CompoundTag tag = getOrCreateTag(player);
        tag.putInt(TAG_LEVEL, 0);
        tag.putInt(TAG_TICKS, 0);
        tag.putInt(TAG_COOLDOWN, 0);
    }

    private static int increaseWarningLevel(Player player) {
        CompoundTag tag = getOrCreateTag(player);
        int level = tag.getInt(TAG_LEVEL);
        if (tag.getInt(TAG_COOLDOWN) <= 0) {
            tag.putInt(TAG_TICKS, 0);
            tag.putInt(TAG_COOLDOWN, WARNING_LEVEL_INCREASE_COOLDOWN);
            level = Math.min(MAX_WARNING_LEVEL, level + 1);
            tag.putInt(TAG_LEVEL, level);
        }
        return level;
    }

    public static void copyOnClone(Player oldPlayer, Player newPlayer) {
        CompoundTag oldData = oldPlayer.getPersistentData();
        if (oldData.contains(TAG_TRACKER, 10)) {
            newPlayer.getPersistentData().put(TAG_TRACKER, oldData.getCompound(TAG_TRACKER).copy());
        }
    }

    private static CompoundTag getOrCreateTag(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(TAG_TRACKER, 10)) {
            data.put(TAG_TRACKER, new CompoundTag());
        }
        return data.getCompound(TAG_TRACKER);
    }
}

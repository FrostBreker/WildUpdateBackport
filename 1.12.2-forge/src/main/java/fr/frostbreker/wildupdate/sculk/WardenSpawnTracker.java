package fr.frostbreker.wildupdate.sculk;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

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

    public static Predicate<EntityLivingBase> WARDEN_CHECK = e -> false;

    private WardenSpawnTracker() {
    }

    public static void tickPlayer(EntityPlayerMP player) {
        NBTTagCompound tag = getOrCreateTag(player);
        int ticks = tag.getInteger(TAG_TICKS);
        int level = tag.getInteger(TAG_LEVEL);
        int cooldown = tag.getInteger(TAG_COOLDOWN);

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

        tag.setInteger(TAG_TICKS, ticks);
        tag.setInteger(TAG_LEVEL, level);
        tag.setInteger(TAG_COOLDOWN, cooldown);
    }

    public static OptionalInt tryWarn(WorldServer level, BlockPos pos, EntityPlayerMP triggerPlayer) {
        if (hasNearbyWarden(level, pos)) {
            return OptionalInt.empty();
        }

        List<EntityPlayerMP> nearby = getNearbyPlayers(level, pos);
        if (!nearby.contains(triggerPlayer)) {
            nearby.add(triggerPlayer);
        }

        if (nearby.stream().anyMatch(WardenSpawnTracker::onCooldown)) {
            return OptionalInt.empty();
        }

        EntityPlayerMP highest = nearby.stream()
                .max(Comparator.comparingInt(WardenSpawnTracker::getWarningLevel))
                .orElse(triggerPlayer);

        int newLevel = increaseWarningLevel(highest);
        NBTTagCompound highestTag = getOrCreateTag(highest);
        for (EntityPlayerMP other : nearby) {
            if (other != highest) {
                other.getEntityData().setTag(TAG_TRACKER, highestTag.copy());
            }
        }
        return OptionalInt.of(newLevel);
    }

    public static boolean hasNearbyWarden(WorldServer level, BlockPos pos) {
        AxisAlignedBB box = new AxisAlignedBB(pos).grow(WARNING_CHECK_HALF);
        return !level.getEntitiesWithinAABB(EntityLivingBase.class, box, WARDEN_CHECK::test).isEmpty();
    }

    private static List<EntityPlayerMP> getNearbyPlayers(WorldServer level, BlockPos pos) {
        Vec3d center = new Vec3d(pos).add(0.5D, 0.5D, 0.5D);
        return level.getPlayers(EntityPlayerMP.class, p -> !p.isSpectator() && p.isEntityAlive() && p.getPositionVector().squareDistanceTo(center) < PLAYER_SEARCH_RADIUS * PLAYER_SEARCH_RADIUS);
    }

    public static boolean onCooldown(EntityPlayer player) {
        return getOrCreateTag(player).getInteger(TAG_COOLDOWN) > 0;
    }

    public static int getWarningLevel(EntityPlayer player) {
        return getOrCreateTag(player).getInteger(TAG_LEVEL);
    }

    public static void setWarningLevel(EntityPlayer player, int level) {
        NBTTagCompound tag = getOrCreateTag(player);
        tag.setInteger(TAG_LEVEL, MathHelper.clamp(level, 0, MAX_WARNING_LEVEL));
        tag.setInteger(TAG_TICKS, 0);
    }

    public static void reset(EntityPlayer player) {
        NBTTagCompound tag = getOrCreateTag(player);
        tag.setInteger(TAG_LEVEL, 0);
        tag.setInteger(TAG_TICKS, 0);
        tag.setInteger(TAG_COOLDOWN, 0);
    }

    private static int increaseWarningLevel(EntityPlayer player) {
        NBTTagCompound tag = getOrCreateTag(player);
        int level = tag.getInteger(TAG_LEVEL);
        if (tag.getInteger(TAG_COOLDOWN) <= 0) {
            tag.setInteger(TAG_TICKS, 0);
            tag.setInteger(TAG_COOLDOWN, WARNING_LEVEL_INCREASE_COOLDOWN);
            level = Math.min(MAX_WARNING_LEVEL, level + 1);
            tag.setInteger(TAG_LEVEL, level);
        }
        return level;
    }

    public static void copyOnClone(EntityPlayer oldPlayer, EntityPlayer newPlayer) {
        NBTTagCompound oldData = oldPlayer.getEntityData();
        if (oldData.hasKey(TAG_TRACKER, 10)) {
            newPlayer.getEntityData().setTag(TAG_TRACKER, oldData.getCompoundTag(TAG_TRACKER).copy());
        }
    }

    private static NBTTagCompound getOrCreateTag(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(TAG_TRACKER, 10)) {
            data.setTag(TAG_TRACKER, new NBTTagCompound());
        }
        return data.getCompoundTag(TAG_TRACKER);
    }
}

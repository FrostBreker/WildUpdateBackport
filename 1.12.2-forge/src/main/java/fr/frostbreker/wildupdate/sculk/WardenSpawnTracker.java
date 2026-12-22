package fr.frostbreker.wildupdate.sculk;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.Predicate;

public final class WardenSpawnTracker {
    public static final int MAX_WARNING_LEVEL = 4;
    private static final String TAG_TRACKER = "warden_spawn_tracker";
    private static final String TAG_TICKS = "ticks_since_last_warning";
    private static final String TAG_LEVEL = "warning_level";
    private static final String TAG_COOLDOWN = "cooldown_ticks";

    public static Predicate<EntityLivingBase> WARDEN_CHECK = e -> false;

    public static void tickPlayer(EntityPlayerMP player) {
        NBTTagCompound tag = getOrCreate(player);
        int ticks = tag.getInteger(TAG_TICKS);
        int level = tag.getInteger(TAG_LEVEL);
        int cooldown = tag.getInteger(TAG_COOLDOWN);
        if (ticks >= 12000) {
            if (level > 0) level--;
            ticks = 0;
        } else {
            ticks++;
        }
        if (cooldown > 0) cooldown--;
        tag.setInteger(TAG_TICKS, ticks);
        tag.setInteger(TAG_LEVEL, level);
        tag.setInteger(TAG_COOLDOWN, cooldown);
    }

    public static OptionalInt tryWarn(WorldServer world, BlockPos pos, EntityPlayerMP trigger) {
        if (!world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(pos).grow(24.0D), e -> WARDEN_CHECK.test(e)).isEmpty()) {
            return OptionalInt.empty();
        }
        List<EntityPlayerMP> nearby = new ArrayList<>();
        for (EntityPlayer p : world.playerEntities) {
            if (p instanceof EntityPlayerMP && !p.isSpectator() && p.isEntityAlive() && p.getDistanceSq(pos) <= 256.0D) {
                nearby.add((EntityPlayerMP) p);
            }
        }
        if (!nearby.contains(trigger)) nearby.add(trigger);
        for (EntityPlayerMP p : nearby) {
            if (getOrCreate(p).getInteger(TAG_COOLDOWN) > 0) return OptionalInt.empty();
        }
        EntityPlayerMP highest = nearby.stream().max(Comparator.comparingInt(WardenSpawnTracker::getWarningLevel)).orElse(trigger);
        NBTTagCompound tag = getOrCreate(highest);
        int nextLevel = Math.min(MAX_WARNING_LEVEL, tag.getInteger(TAG_LEVEL) + 1);
        tag.setInteger(TAG_LEVEL, nextLevel);
        tag.setInteger(TAG_TICKS, 0);
        tag.setInteger(TAG_COOLDOWN, 200);
        for (EntityPlayerMP other : nearby) {
            if (other != highest) other.getEntityData().setTag(TAG_TRACKER, tag.copy());
        }
        return OptionalInt.of(nextLevel);
    }

    public static int getWarningLevel(EntityPlayer player) {
        return getOrCreate(player).getInteger(TAG_LEVEL);
    }

    public static void setWarningLevel(EntityPlayer player, int level) {
        NBTTagCompound tag = getOrCreate(player);
        tag.setInteger(TAG_LEVEL, MathHelper.clamp(level, 0, MAX_WARNING_LEVEL));
        tag.setInteger(TAG_TICKS, 0);
    }

    public static void reset(EntityPlayer player) {
        NBTTagCompound tag = getOrCreate(player);
        tag.setInteger(TAG_LEVEL, 0);
        tag.setInteger(TAG_TICKS, 0);
        tag.setInteger(TAG_COOLDOWN, 0);
    }

    public static void copyOnClone(EntityPlayer oldP, EntityPlayer newP) {
        if (oldP.getEntityData().hasKey(TAG_TRACKER, 10)) {
            newP.getEntityData().setTag(TAG_TRACKER, oldP.getEntityData().getCompoundTag(TAG_TRACKER).copy());
        }
    }

    private static NBTTagCompound getOrCreate(EntityPlayer player) {
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(TAG_TRACKER, 10)) data.setTag(TAG_TRACKER, new NBTTagCompound());
        return data.getCompoundTag(TAG_TRACKER);
    }

    private WardenSpawnTracker() {
    }
}

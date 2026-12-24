package fr.frostbreker.wildupdate.tileentity;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.BlockSculkShrieker;
import fr.frostbreker.wildupdate.effect.PotionDarkness;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import java.util.OptionalInt;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;

public class TileSculkShrieker extends TileSculk {
    public static final int LISTENER_RANGE = 8;
    private static final int SHRIEKING_TICKS = 90;
    private static final int DARKNESS_RADIUS = 40;
    private static final int DARKNESS_DURATION = 260;

    private int warningLevel;

    /** The player behind an entity: itself, its rider, its shooter or its thrower. */
    @Nullable
    public static EntityPlayerMP tryGetPlayer(@Nullable Entity entity) {
        if (entity == null || entity instanceof EntityPlayerMP) {
            return (EntityPlayerMP) entity;
        }
        if (entity.getControllingPassenger() instanceof EntityPlayerMP) {
            return (EntityPlayerMP) entity.getControllingPassenger();
        }
        if (Vibrations.ownerOf(entity) instanceof EntityPlayerMP) {
            return (EntityPlayerMP) Vibrations.ownerOf(entity);
        }
        if (entity instanceof EntityItem && ((EntityItem) entity).getThrower() != null) {
            EntityPlayer thrower = entity.world.getPlayerEntityByName(((EntityItem) entity).getThrower());
            return thrower instanceof EntityPlayerMP ? (EntityPlayerMP) thrower : null;
        }
        return null;
    }

    public void tryShriek(WorldServer world, @Nullable EntityPlayerMP player) {
        IBlockState state = this.state();
        if (player == null || !(state.getBlock() instanceof BlockSculkShrieker) || state.getValue(BlockSculkShrieker.SHRIEKING)) {
            return;
        }
        this.warningLevel = 0;
        if (this.canRespond(world, state)) {
            OptionalInt warning = WardenSpawnTracker.tryWarn(world, this.pos, player);
            if (!warning.isPresent()) {
                return;
            }
            this.warningLevel = warning.getAsInt();
        }
        world.setBlockState(this.pos, state.withProperty(BlockSculkShrieker.SHRIEKING, true), 2);
        world.scheduleUpdate(this.pos, state.getBlock(), SHRIEKING_TICKS);
        this.markDirty();
        WildNetwork.sendAround(world, this.pos, 64.0D, new WildNetwork.PacketLevelEvent(WildNetwork.PacketLevelEvent.EVENT_SCULK_SHRIEK, this.pos, 0));
        Vibrations.wardensHear(world, this.pos, player);
    }

    private boolean canRespond(WorldServer world, IBlockState state) {
        return state.getValue(BlockSculkShrieker.CAN_SUMMON) && world.getDifficulty() != EnumDifficulty.PEACEFUL
                && (!world.getGameRules().hasRule(WildUpdateMod.RULE_DO_WARDEN_SPAWNING) || world.getGameRules().getBoolean(WildUpdateMod.RULE_DO_WARDEN_SPAWNING))
                && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_WARDEN);
    }

    /** @param state the shrieker, which may be gone already */
    public void tryRespond(WorldServer world, IBlockState state) {
        if (this.warningLevel <= 0 || !this.canRespond(world, state)) {
            return;
        }
        if (this.warningLevel < WardenSpawnTracker.MAX_WARNING_LEVEL || !EntityWarden.trySummonWarden(world, this.pos)) {
            this.playWardenReplySound(world);
        }
        applyDarknessAround(world, new Vec3d(this.pos).add(0.5D, 0.5D, 0.5D), null, DARKNESS_RADIUS);
    }

    private void playWardenReplySound(WorldServer world) {
        SoundEvent sound = this.warningLevel == 1 ? ModSounds.WARDEN_NEARBY_CLOSE : this.warningLevel == 2 ? ModSounds.WARDEN_NEARBY_CLOSER
                : this.warningLevel == 3 ? ModSounds.WARDEN_NEARBY_CLOSEST : ModSounds.WARDEN_LISTENING_ANGRY;
        BlockPos from = this.pos.add(world.rand.nextInt(21) - 10, world.rand.nextInt(21) - 10, world.rand.nextInt(21) - 10);
        world.playSound(null, from, sound, SoundCategory.HOSTILE, 5.0F, 1.0F);
    }

    public static void applyDarknessAround(WorldServer world, Vec3d center, @Nullable Entity source, double radius) {
        for (EntityPlayer player : world.playerEntities) {
            if (player.capabilities.isCreativeMode || player.isSpectator() || player.getPositionVector().squareDistanceTo(center) >= radius * radius
                    || source != null && player.isOnSameTeam(source)) {
                continue;
            }
            PotionEffect existing = player.getActivePotionEffect(PotionDarkness.DARKNESS);
            if (existing == null || existing.getDuration() < 200) {
                player.addPotionEffect(new PotionEffect(PotionDarkness.DARKNESS, DARKNESS_DURATION, 0, false, false));
            }
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.warningLevel = tag.getInteger("warning_level");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("warning_level", this.warningLevel);
        return tag;
    }
}

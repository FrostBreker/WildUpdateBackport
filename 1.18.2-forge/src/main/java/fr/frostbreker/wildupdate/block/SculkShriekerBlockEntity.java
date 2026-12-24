package fr.frostbreker.wildupdate.block;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModBlockEntities;
import fr.frostbreker.wildupdate.init.ModEffects;
import fr.frostbreker.wildupdate.init.ModGameRules;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildLevelEventPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.OptionalInt;
import java.util.function.BiFunction;
import javax.annotation.Nullable;

public class SculkShriekerBlockEntity extends BlockEntity {
    public static final int LISTENER_RANGE = 8;
    private static final int SHRIEKING_TICKS = 90;
    private static final int DARKNESS_RADIUS = 40;
    private static final int DARKNESS_DURATION = 260;

    /** Hook wired in Phase E (Warden) to summon a Warden emerging near the shrieker. */
    public static BiFunction<ServerLevel, BlockPos, Boolean> WARDEN_SUMMONER = (level, pos) -> false;

    private int warningLevel;

    public SculkShriekerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SCULK_SHRIEKER.get(), pos, state);
    }

    @Nullable
    public static ServerPlayer tryGetPlayer(@Nullable Entity entity) {
        if (entity instanceof ServerPlayer sp) {
            return sp;
        }
        if (entity != null && entity.getControllingPassenger() instanceof ServerPlayer sp) {
            return sp;
        }
        if (entity instanceof Projectile proj && proj.getOwner() instanceof ServerPlayer sp) {
            return sp;
        }
        if (entity instanceof ItemEntity item && item.getThrower() != null && item.level instanceof ServerLevel sl) {
            Entity thrower = sl.getEntity(item.getThrower());
            if (thrower instanceof ServerPlayer sp) {
                return sp;
            }
        }
        return null;
    }

    public void tryShriek(ServerLevel level, @Nullable ServerPlayer player) {
        if (player == null) return;
        BlockState state = this.getBlockState();
        if (state.getValue(SculkShriekerBlock.SHRIEKING)) return;

        this.warningLevel = 0;
        if (this.canRespond(level) && !this.tryToWarn(level, player)) {
            return;
        }
        this.shriek(level, player);
    }

    private boolean tryToWarn(ServerLevel level, ServerPlayer player) {
        OptionalInt result = WardenSpawnTracker.tryWarn(level, this.worldPosition, player);
        result.ifPresent(lvl -> this.warningLevel = lvl);
        return result.isPresent();
    }

    private void shriek(ServerLevel level, @Nullable Entity source) {
        BlockPos pos = this.worldPosition;
        BlockState state = this.getBlockState();
        level.setBlock(pos, state.setValue(SculkShriekerBlock.SHRIEKING, true), 2);
        level.scheduleTick(pos, state.getBlock(), SHRIEKING_TICKS);

        WildNetwork.CHANNEL.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 64.0D, level.dimension())),
                new WildLevelEventPacket(WildLevelEventPacket.EVENT_SCULK_SHRIEK, pos, 0)
        );
        Vibrations.wardensHear(level, pos, source);
    }

    private boolean canRespond(ServerLevel level) {
        return this.getBlockState().getValue(SculkShriekerBlock.CAN_SUMMON)
                && level.getDifficulty() != Difficulty.PEACEFUL
                && level.getGameRules().getBoolean(ModGameRules.RULE_DO_WARDEN_SPAWNING)
                && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_WARDEN);
    }

    public void tryRespond(ServerLevel level) {
        if (this.canRespond(level) && this.warningLevel > 0) {
            if (!this.trySummonWarden(level)) {
                this.playWardenReplySound(level);
            }
            applyDarknessAround(level, Vec3.atCenterOf(this.worldPosition), null, DARKNESS_RADIUS);
        }
    }

    private void playWardenReplySound(ServerLevel level) {
        SoundEvent sound = switch (this.warningLevel) {
            case 1 -> ModSounds.WARDEN_NEARBY_CLOSE.get();
            case 2 -> ModSounds.WARDEN_NEARBY_CLOSER.get();
            case 3 -> ModSounds.WARDEN_NEARBY_CLOSEST.get();
            default -> ModSounds.WARDEN_LISTENING_ANGRY.get();
        };
        int ox = this.worldPosition.getX() + level.random.nextInt(21) - 10;
        int oy = this.worldPosition.getY() + level.random.nextInt(21) - 10;
        int oz = this.worldPosition.getZ() + level.random.nextInt(21) - 10;
        level.playSound(null, ox, oy, oz, sound, SoundSource.HOSTILE, 5.0F, 1.0F);
    }

    private boolean trySummonWarden(ServerLevel level) {
        if (this.warningLevel < WardenSpawnTracker.MAX_WARNING_LEVEL) {
            return false;
        }
        return WARDEN_SUMMONER.apply(level, this.worldPosition);
    }

    public static void applyDarknessAround(ServerLevel level, Vec3 center, @Nullable Entity source, int radius) {
        MobEffectInstance effect = new MobEffectInstance(ModEffects.DARKNESS.get(), DARKNESS_DURATION, 0, false, false);
        for (ServerPlayer player : level.getPlayers(p ->
                p.gameMode.isSurvival()
                        && p.position().closerThan(center, radius)
                        && (source == null || !p.isAlliedTo(source)))) {
            MobEffectInstance existing = player.getEffect(ModEffects.DARKNESS.get());
            if (existing == null || existing.getAmplifier() < effect.getAmplifier() || existing.getDuration() < 200) {
                player.addEffect(new MobEffectInstance(effect));
            }
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.warningLevel = tag.getInt("warning_level");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("warning_level", this.warningLevel);
    }
}

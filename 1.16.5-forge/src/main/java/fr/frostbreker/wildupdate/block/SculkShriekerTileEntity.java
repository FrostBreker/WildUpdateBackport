package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModEffects;
import fr.frostbreker.wildupdate.init.ModGameRules;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTileEntities;
import fr.frostbreker.wildupdate.network.WildLevelEventPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.EffectInstance;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.OptionalInt;
import java.util.function.BiFunction;

public class SculkShriekerTileEntity extends TileEntity {
    public static final int LISTENER_RANGE = 8;
    private static final int SHRIEKING_TICKS = 90;
    private static final int DARKNESS_RADIUS = 40;
    private static final int DARKNESS_DURATION = 260;

    public static BiFunction<ServerWorld, BlockPos, Boolean> WARDEN_SUMMONER = (level, pos) -> false;

    private int warningLevel;

    public SculkShriekerTileEntity() {
        super(ModTileEntities.SCULK_SHRIEKER.get());
    }

    @Nullable
    public static ServerPlayerEntity tryGetPlayer(@Nullable Entity entity) {
        if (entity instanceof ServerPlayerEntity) {
            return (ServerPlayerEntity) entity;
        }
        if (entity != null && entity.getControllingPassenger() instanceof ServerPlayerEntity) {
            return (ServerPlayerEntity) entity.getControllingPassenger();
        }
        if (entity instanceof ProjectileEntity) {
            Entity owner = ((ProjectileEntity) entity).getOwner();
            if (owner instanceof ServerPlayerEntity) {
                return (ServerPlayerEntity) owner;
            }
        }
        if (entity instanceof ItemEntity && entity.level instanceof ServerWorld) {
            ItemEntity item = (ItemEntity) entity;
            if (item.getThrower() != null) {
                Entity thrower = ((ServerWorld) entity.level).getEntity(item.getThrower());
                if (thrower instanceof ServerPlayerEntity) {
                    return (ServerPlayerEntity) thrower;
                }
            }
        }
        return null;
    }

    public void tryShriek(ServerWorld level, @Nullable ServerPlayerEntity player) {
        if (player == null) return;
        BlockState state = this.getBlockState();
        if (state.getValue(SculkShriekerBlock.SHRIEKING)) return;

        this.warningLevel = 0;
        if (canRespond(level, state) && !this.tryToWarn(level, player)) {
            return;
        }
        this.shriek(level, player);
    }

    private boolean tryToWarn(ServerWorld level, ServerPlayerEntity player) {
        OptionalInt result = WardenSpawnTracker.tryWarn(level, this.worldPosition, player);
        result.ifPresent(lvl -> this.warningLevel = lvl);
        return result.isPresent();
    }

    private void shriek(ServerWorld level, @Nullable Entity source) {
        BlockPos pos = this.worldPosition;
        BlockState state = this.getBlockState();
        level.setBlock(pos, state.setValue(SculkShriekerBlock.SHRIEKING, true), 2);
        level.getBlockTicks().scheduleTick(pos, state.getBlock(), SHRIEKING_TICKS);

        WildNetwork.CHANNEL.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 64.0D, level.dimension())),
                new WildLevelEventPacket(WildLevelEventPacket.EVENT_SCULK_SHRIEK, pos, 0)
        );
        Vibrations.wardensHear(level, pos, source);
    }

    private static boolean canRespond(ServerWorld level, BlockState state) {
        return state.getValue(SculkShriekerBlock.CAN_SUMMON)
                && level.getDifficulty() != Difficulty.PEACEFUL
                && (ModGameRules.RULE_DO_WARDEN_SPAWNING == null || level.getGameRules().getBoolean(ModGameRules.RULE_DO_WARDEN_SPAWNING))
                && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_WARDEN);
    }

    public void tryRespond(ServerWorld level, BlockState state) {
        if (canRespond(level, state) && this.warningLevel > 0) {
            if (!this.trySummonWarden(level)) {
                this.playWardenReplySound(level);
            }
            applyDarknessAround(level, Vector3d.atCenterOf(this.worldPosition), null, DARKNESS_RADIUS);
        }
    }

    private void playWardenReplySound(ServerWorld level) {
        SoundEvent sound;
        switch (this.warningLevel) {
            case 1: sound = ModSounds.WARDEN_NEARBY_CLOSE.get(); break;
            case 2: sound = ModSounds.WARDEN_NEARBY_CLOSER.get(); break;
            case 3: sound = ModSounds.WARDEN_NEARBY_CLOSEST.get(); break;
            default: sound = ModSounds.WARDEN_LISTENING_ANGRY.get(); break;
        }
        int ox = this.worldPosition.getX() + level.random.nextInt(21) - 10;
        int oy = this.worldPosition.getY() + level.random.nextInt(21) - 10;
        int oz = this.worldPosition.getZ() + level.random.nextInt(21) - 10;
        level.playSound(null, ox, oy, oz, sound, SoundCategory.HOSTILE, 5.0F, 1.0F);
    }

    private boolean trySummonWarden(ServerWorld level) {
        if (this.warningLevel < WardenSpawnTracker.MAX_WARNING_LEVEL) {
            return false;
        }
        return WARDEN_SUMMONER.apply(level, this.worldPosition);
    }

    public static void applyDarknessAround(ServerWorld level, Vector3d center, @Nullable Entity source, int radius) {
        EffectInstance effect = new EffectInstance(ModEffects.DARKNESS.get(), DARKNESS_DURATION, 0, false, false);
        for (ServerPlayerEntity player : level.getPlayers(p ->
                p.gameMode.isSurvival()
                        && p.position().closerThan(center, radius)
                        && (source == null || !p.isAlliedTo(source)))) {
            EffectInstance existing = player.getEffect(ModEffects.DARKNESS.get());
            if (existing == null || existing.getAmplifier() < effect.getAmplifier() || existing.getDuration() < 200) {
                player.addEffect(new EffectInstance(effect));
            }
        }
    }

    @Override
    public void load(BlockState state, CompoundNBT tag) {
        super.load(state, tag);
        this.warningLevel = tag.getInt("warning_level");
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        super.save(tag);
        tag.putInt("warning_level", this.warningLevel);
        return tag;
    }
}

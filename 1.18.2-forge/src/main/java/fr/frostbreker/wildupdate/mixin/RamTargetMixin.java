package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTags;
import fr.frostbreker.wildupdate.item.GoatHornInstrument;
import fr.frostbreker.wildupdate.item.GoatHornItem;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.RamTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Function;

/**
 * Vanilla 1.19 Goat horn snapping: when a 1.18.2 Goat rams a block in #minecraft:snaps_goat_horn,
 * drops a Goat Horn (regular or screaming) and tracks HasLeftHorn/HasRightHorn in persistent data.
 */
@Mixin(RamTarget.class)
public abstract class RamTargetMixin<E extends PathfinderMob> {
    @Shadow
    private Vec3 ramDirection;

    @Shadow
    @Final
    private Function<E, SoundEvent> getImpactSound;

    @Shadow
    protected abstract void finishRam(ServerLevel level, E mob);

    @Inject(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/PathfinderMob;J)V", at = @At("TAIL"))
    private void wildupdate$checkHornSnap(ServerLevel level, E mob, long gameTime, CallbackInfo ci) {
        if (!(mob instanceof Goat goat) || goat.isBaby()) {
            return;
        }
        if (this.ramDirection == null || this.ramDirection.equals(Vec3.ZERO)) {
            return;
        }
        Vec3 norm = this.ramDirection.normalize();
        BlockPos frontPos = new BlockPos(
                mob.getX() + norm.x,
                mob.getY(),
                mob.getZ() + norm.z
        );
        boolean hitsSnapBlock = level.getBlockState(frontPos).is(ModTags.Blocks.SNAPS_GOAT_HORN)
                || level.getBlockState(frontPos.above()).is(ModTags.Blocks.SNAPS_GOAT_HORN);
        if (!hitsSnapBlock) {
            return;
        }

        level.playSound(null, goat, this.getImpactSound.apply(mob), SoundSource.HOSTILE, 1.0F, 1.0F);
        if (wildupdate$tryDropHorn(level, goat)) {
            SoundEvent breakSound = goat.isScreamingGoat()
                    ? ModSounds.GOAT_SCREAMING_HORN_BREAK.get()
                    : ModSounds.GOAT_HORN_BREAK.get();
            level.playSound(null, goat, breakSound, SoundSource.HOSTILE, 1.0F, 1.0F);
        }
        this.finishRam(level, mob);
    }

    private static boolean wildupdate$tryDropHorn(ServerLevel level, Goat goat) {
        CompoundTag data = goat.getPersistentData();
        boolean hasLeft = !data.contains("HasLeftHorn") || data.getBoolean("HasLeftHorn");
        boolean hasRight = !data.contains("HasRightHorn") || data.getBoolean("HasRightHorn");
        if (!hasLeft && !hasRight) {
            return false;
        }
        if (!hasLeft) {
            data.putBoolean("HasRightHorn", false);
        } else if (!hasRight) {
            data.putBoolean("HasLeftHorn", false);
        } else if (goat.getRandom().nextBoolean()) {
            data.putBoolean("HasLeftHorn", false);
        } else {
            data.putBoolean("HasRightHorn", false);
        }

        GoatHornInstrument inst = goat.isScreamingGoat()
                ? GoatHornInstrument.randomScreaming(goat.getRandom())
                : GoatHornInstrument.randomRegular(goat.getRandom());
        ItemStack horn = GoatHornItem.create(inst);
        double dx = Mth.randomBetween(goat.getRandom(), -0.2F, 0.2F);
        double dy = Mth.randomBetween(goat.getRandom(), 0.3F, 0.7F);
        double dz = Mth.randomBetween(goat.getRandom(), -0.2F, 0.2F);
        ItemEntity itemEntity = new ItemEntity(level, goat.getX(), goat.getY() + 0.5D, goat.getZ(), horn, dx, dy, dz);
        level.addFreshEntity(itemEntity);
        return true;
    }
}

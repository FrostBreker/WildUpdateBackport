package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.entity.GoatHorns;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Horns grow when a kid becomes an adult; some goats spawn with only one. */
@Mixin(Goat.class)
public abstract class GoatMixin {
    @Inject(method = "ageBoundaryReached", at = @At("TAIL"))
    private void wildupdate$growHorns(CallbackInfo ci) {
        Goat goat = (Goat) (Object) this;
        if (!goat.level.isClientSide && !goat.isBaby()) {
            GoatHorns.set(goat, true, true);
        }
    }

    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void wildupdate$loseHorn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type,
                                     SpawnGroupData data, CompoundTag tag, CallbackInfoReturnable<SpawnGroupData> cir) {
        GoatHorns.onSpawn((Goat) (Object) this, level.getRandom());
    }
}

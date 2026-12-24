package fr.frostbreker.wildupdate.mixin;

import net.minecraft.entity.LivingEntity;
import fr.frostbreker.wildupdate.entity.GoatHorns;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.entity.AgeableEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A goat of Caves and Cliffs Backport that rams a block of #minecraft:snaps_goat_horn instead of its target loses a
 * horn, as in 1.19. Nothing happens when that mod is not there.
 */
@Pseudo
@Mixin(targets = "fr.frostbreker.cavesandcliffs.entity.ai.RamGoal", remap = false)
public abstract class RamGoalMixin {
    @Shadow(remap = false)
    private void finishRam() {
        throw new AssertionError();
    }

    @Inject(method = "tickRam", at = @At("HEAD"), cancellable = true, remap = false)
    private void wildupdate$snapHorn(CallbackInfo ci) {
        AgeableEntity goat = GoatHorns.ownerOf((Goal) (Object) this);
        if (goat == null || !goat.level.getEntitiesOfClass(LivingEntity.class, goat.getBoundingBox(), e -> !GoatHorns.isGoat(e)).isEmpty()) {
            return;
        }
        BlockPos front = new BlockPos(goat.position().add(goat.getDeltaMovement().multiply(1.0D, 0.0D, 1.0D).normalize()));
        if (!goat.level.getBlockState(front).is(ModTags.Blocks.SNAPS_GOAT_HORN)
                && !goat.level.getBlockState(front.above()).is(ModTags.Blocks.SNAPS_GOAT_HORN)) {
            return;
        }
        SoundEvent impact = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("cavesandcliffs",
                GoatHorns.isScreaming(goat) ? "entity.goat.screaming.ram_impact" : "entity.goat.ram_impact"));
        if (impact != null) {
            goat.level.playSound(null, goat, impact, SoundCategory.HOSTILE, 1.0F, 1.0F);
        }
        if (GoatHorns.drop(goat)) {
            goat.level.playSound(null, goat, ModSounds.GOAT_HORN_BREAK.get(), SoundCategory.HOSTILE, 1.0F, 1.0F);
        }
        this.finishRam();
        ci.cancel();
    }
}

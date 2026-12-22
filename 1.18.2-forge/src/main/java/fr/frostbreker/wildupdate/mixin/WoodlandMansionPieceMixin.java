package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.WoodlandMansionPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

/**
 * Handles the 1.19 "Group of Allays" data marker in Woodland Mansion jail rooms,
 * spawning 1-3 persistent Allays.
 */
@Mixin(WoodlandMansionPieces.WoodlandMansionPiece.class)
public abstract class WoodlandMansionPieceMixin {

    @Inject(method = "handleDataMarker", at = @At("HEAD"), cancellable = true)
    private void wildupdate$spawnMansionAllays(String name, BlockPos pos, ServerLevelAccessor level,
                                               Random random, BoundingBox box, CallbackInfo ci) {
        if ("Group of Allays".equals(name)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            if (BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ALLAY)) {
                int count = 1 + random.nextInt(3);
                for (int i = 0; i < count; i++) {
                    AllayEntity allay = ModEntities.ALLAY.get().create(level.getLevel());
                    if (allay != null) {
                        allay.setPersistenceRequired();
                        allay.moveTo(pos, 0.0F, 0.0F);
                        allay.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
                        level.addFreshEntityWithPassengers(allay);
                    }
                }
            }
            ci.cancel();
        }
    }
}

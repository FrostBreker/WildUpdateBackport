package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.init.ModEntities;
import net.minecraft.block.Blocks;
import net.minecraft.entity.SpawnReason;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.world.IServerWorld;
import net.minecraft.world.gen.feature.structure.WoodlandMansionPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin(WoodlandMansionPieces.MansionTemplate.class)
public abstract class WoodlandMansionPieceMixin {

    @Inject(method = "handleDataMarker", at = @At("HEAD"), cancellable = true)
    private void wildupdate$spawnMansionAllays(String name, BlockPos pos, IServerWorld level,
                                               Random random, MutableBoundingBox box, CallbackInfo ci) {
        if ("Group of Allays".equals(name)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            if (BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ALLAY)) {
                int count = 1 + random.nextInt(3);
                for (int i = 0; i < count; i++) {
                    AllayEntity allay = ModEntities.ALLAY.get().create(level.getLevel());
                    if (allay != null) {
                        allay.setPersistenceRequired();
                        allay.moveTo(pos, 0.0F, 0.0F);
                        allay.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), SpawnReason.STRUCTURE, null, null);
                        level.addFreshEntityWithPassengers(allay);
                    }
                }
            }
            ci.cancel();
        }
    }
}

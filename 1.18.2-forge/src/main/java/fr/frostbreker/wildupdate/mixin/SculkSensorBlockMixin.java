package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.block.SculkShriekerBlockEntity;
import fr.frostbreker.wildupdate.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;
import java.util.List;

/**
 * Links vanilla 1.18.2 SculkSensorBlock#activate to nearby SculkShriekerBlockEntities (within 8 blocks),
 * emulating 1.19's sculk_sensor_tendrils_clicking game event.
 */
@Mixin(SculkSensorBlock.class)
public abstract class SculkSensorBlockMixin {
    @Inject(method = "activate", at = @At("TAIL"))
    private static void wildupdate$notifyShriekers(Level level, BlockPos pos, BlockState state, int power, CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        List<ServerPlayer> players = serverLevel.getEntitiesOfClass(
                ServerPlayer.class,
                new AABB(pos).inflate(10.0D),
                p -> !p.isSpectator() && !p.isCreative() && p.isAlive() && !p.isSteppingCarefully()
        );
        if (players.isEmpty()) {
            return;
        }
        players.sort(Comparator.comparingDouble(p -> p.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)));
        ServerPlayer nearestPlayer = players.get(0);

        int r = SculkShriekerBlockEntity.LISTENER_RANGE;
        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (check.distSqr(pos) <= r * r) {
                serverLevel.getBlockEntity(check, ModBlockEntities.SCULK_SHRIEKER.get())
                        .ifPresent(shrieker -> shrieker.tryShriek(serverLevel, nearestPlayer));
            }
        }
    }
}

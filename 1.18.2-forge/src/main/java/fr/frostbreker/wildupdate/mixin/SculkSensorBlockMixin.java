package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The 1.19 sculk sensor: its click is heard by shriekers and wardens, and stepping on it always sets it off. */
@Mixin(SculkSensorBlock.class)
public abstract class SculkSensorBlockMixin extends BaseEntityBlock {
    private SculkSensorBlockMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "activate", at = @At("TAIL"))
    private static void wildupdate$click(Level level, BlockPos pos, BlockState state, int power, CallbackInfo ci) {
        if (level instanceof ServerLevel serverLevel) {
            Vibrations.onSensorClick(serverLevel, pos);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel && SculkSensorBlock.canActivate(state) && !(entity instanceof WardenEntity)) {
            Vibrations.setSensorCause(entity);
            SculkSensorBlock.activate(level, pos, state, 15);
            Vibrations.setSensorCause(null);
        }
        super.stepOn(level, pos, state, entity);
    }
}

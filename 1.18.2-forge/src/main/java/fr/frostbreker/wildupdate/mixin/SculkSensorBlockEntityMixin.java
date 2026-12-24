package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.wildupdate.init.ModGameEvents;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Gives the vibrations of 1.19 their comparator signal. */
@Mixin(SculkSensorBlockEntity.class)
public abstract class SculkSensorBlockEntityMixin {
    @Redirect(method = "onSignalReceive", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/Object2IntMap;getInt(Ljava/lang/Object;)I", remap = false))
    private int wildupdate$frequency(Object2IntMap<GameEvent> frequencies, Object event) {
        int added = ModGameEvents.frequency((GameEvent) event);
        return added > 0 ? added : frequencies.getInt(event);
    }
}

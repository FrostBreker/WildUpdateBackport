package fr.frostbreker.wildupdate.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Invoker("shouldDropExperience")
    boolean wildupdate$shouldDropExperience();

    @Invoker("getExperienceReward")
    int wildupdate$getExperienceReward(PlayerEntity player);

    @Accessor("lastHurtByPlayer")
    PlayerEntity wildupdate$getLastHurtByPlayer();
}

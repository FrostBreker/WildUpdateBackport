package fr.frostbreker.wildupdate.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Invoker("getExperienceReward")
    int wildupdate$getExperienceReward(Player killer);

    @Invoker("shouldDropExperience")
    boolean wildupdate$shouldDropExperience();

    @Accessor("lastHurtByPlayer")
    Player wildupdate$getLastHurtByPlayer();
}

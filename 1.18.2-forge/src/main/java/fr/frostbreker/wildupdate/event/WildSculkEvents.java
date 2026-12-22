package fr.frostbreker.wildupdate.event;

import fr.frostbreker.wildupdate.block.SculkCatalystBlockEntity;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import fr.frostbreker.wildupdate.init.ModBlockEntities;
import fr.frostbreker.wildupdate.init.ModTags;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

public class WildSculkEvents {

    @SubscribeEvent
    public void onVanillaGameEvent(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        GameEvent ge = event.getVanillaEvent();
        Entity cause = event.getCause();
        BlockPos pos = event.getEventPosition();

        // Wardens never detect their own footsteps or sounds
        if (cause instanceof WardenEntity) {
            return;
        }

        // 1.19: a vibration whose block is in #dampens_vibrations (placing or breaking wool, stepping on wool or a
        // carpet) is heard by nothing, vanilla sculk sensors included, so the event is cancelled.
        boolean movement = ge == GameEvent.STEP || ge == GameEvent.HIT_GROUND;
        if (serverLevel.getBlockState(pos).is(ModTags.Blocks.DAMPENS_VIBRATIONS)
                || movement && serverLevel.getBlockState(pos.below()).is(ModTags.Blocks.DAMPENS_VIBRATIONS)) {
            event.setCanceled(true);
            return;
        }
        // Ignore sneaking footsteps
        if (cause != null && cause.isSteppingCarefully()
                && (ge == GameEvent.STEP || ge == GameEvent.HIT_GROUND || ge == GameEvent.PROJECTILE_SHOOT)) {
            return;
        }

        // Notify all Wardens within 16 blocks so they hear walking, block breaks, projectiles, etc.
        List<WardenEntity> wardens = serverLevel.getEntitiesOfClass(
                WardenEntity.class,
                new AABB(pos).inflate(16.0D),
                w -> w.isAlive() && !w.isNoAi() && w != cause
                        && !(cause == null && w.blockPosition().closerThan(pos, 3.0D))
                        && w.blockPosition().closerThan(pos, 16.0D)
        );
        for (WardenEntity warden : wardens) {
            warden.onVibrationHeard(pos, cause);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer sp) {
            WardenSpawnTracker.tickPlayer(sp);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        WardenSpawnTracker.copyOnClone(event.getOriginal(), event.getPlayer());
    }

    /** A death without a player drops no experience, but in 1.19 it feeds the catalyst all the same. */
    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.level instanceof ServerLevel level && !(entity.getKillCredit() instanceof Player)
                && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            int xp = entity.isBaby() ? 0 : entity instanceof Enemy ? 5 : entity instanceof Animal ? 2 : 0;
            feedCatalyst(level, entity.blockPosition(), xp);
        }
    }

    /** Killed by a player: this event has the real amount, which feeds the catalyst instead of dropping as orbs. */
    @SubscribeEvent
    public void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.level instanceof ServerLevel level
                && feedCatalyst(level, entity.blockPosition(), event.getDroppedExperience())) {
            event.setDroppedExperience(0);
            if (event.getAttackingPlayer() instanceof ServerPlayer killer && fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.KILL_MOB_NEAR_SCULK_CATALYST != null) {
                fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.KILL_MOB_NEAR_SCULK_CATALYST.trigger(killer);
            }
        }
    }

    private static boolean feedCatalyst(ServerLevel level, BlockPos deathPos, int xp) {
        if (xp <= 0) {
            return false;
        }
        int r = SculkCatalystBlockEntity.LISTENER_RANGE;
        SculkCatalystBlockEntity nearest = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos check : BlockPos.betweenClosed(deathPos.offset(-r, -r, -r), deathPos.offset(r, r, r))) {
            double d = check.distSqr(deathPos);
            if (d <= r * r && d < bestDist) {
                var opt = level.getBlockEntity(check, ModBlockEntities.SCULK_CATALYST.get());
                if (opt.isPresent()) {
                    nearest = opt.get();
                    bestDist = d;
                }
            }
        }
        if (nearest == null) {
            return false;
        }
        nearest.onEntityDieNearby(level, deathPos, xp);
        return true;
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getState().is(Blocks.SCULK_SENSOR)) {
            int silk = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, event.getPlayer().getMainHandItem());
            event.setExpToDrop(silk == 0 ? 5 : 0);
        }
    }
}

package fr.frostbreker.wildupdate.event;

import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.block.SculkCatalystBlockEntity;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModGameEvents;
import fr.frostbreker.wildupdate.mixin.LivingEntityAccessor;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;

public class WildSculkEvents {
    private static final String EXPERIENCE_CONSUMED = "wildupdate:experience_consumed";

    @SubscribeEvent
    public void onVanillaGameEvent(VanillaGameEvent event) {
        // Entities also mount in a chunk that is still being made or loaded: asking the level for a block there would freeze the game.
        if (!(event.getLevel() instanceof ServerLevel level) || !Vibrations.isReady(level, event.getEventPosition())) {
            return;
        }
        // Wool and carpets: heard by nothing, vanilla sculk sensors included.
        if (Vibrations.isDampened(level, event.getVanillaEvent(), event.getEventPosition())) {
            event.setCanceled(true);
            return;
        }
        Vibrations.onGameEvent(level, event.getVanillaEvent(), event.getCause(), event.getEventPosition());
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.world instanceof ServerLevel level) {
            Vibrations.tick(level);
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        Vibrations.clear();
    }

    /** Lowest priority: the teleport did happen. The entity is still at its former place. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity().level instanceof ServerLevel level && (event instanceof EntityTeleportEvent.EnderEntity
                || event instanceof EntityTeleportEvent.ChorusFruit)) {
            level.gameEvent(event.getEntity(), ModGameEvents.TELEPORT, event.getEntity().blockPosition());
        }
    }

    @SubscribeEvent
    public void onItemUseStop(LivingEntityUseItemEvent.Stop event) {
        onItemUseEnd(event);
    }

    @SubscribeEvent
    public void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        onItemUseEnd(event);
    }

    private static void onItemUseEnd(LivingEntityUseItemEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.level instanceof ServerLevel level) {
            level.gameEvent(entity, ModGameEvents.ITEM_INTERACT_FINISH, entity.blockPosition());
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

    /**
     * A catalyst within 8 blocks takes the experience of every death, with or without a player, and blooms even for a
     * mob that has none to give. A mob dies before it drops its experience, so the drop is cancelled below.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (!(entity.level instanceof ServerLevel level)) {
            return;
        }
        SculkCatalystBlockEntity catalyst = findCatalyst(level, entity.blockPosition());
        if (catalyst == null) {
            return;
        }
        LivingEntityAccessor accessor = (LivingEntityAccessor) entity;
        int xp = accessor.wildupdate$shouldDropExperience() ? getExperience(entity, accessor) : 0;
        catalyst.onEntityDieNearby(level, new BlockPos(entity.getX(), entity.getY() + 0.5D, entity.getZ()), xp);
        entity.getPersistentData().putBoolean(EXPERIENCE_CONSUMED, true);
        if (xp > 0 && entity.getLastHurtByMob() instanceof ServerPlayer player) {
            ModCriteriaTriggers.KILL_MOB_NEAR_SCULK_CATALYST.trigger(player);
        }
    }

    /** What a player would get out of this mob; players and mobs of other mods may read the killer. */
    private static int getExperience(LivingEntity entity, LivingEntityAccessor accessor) {
        try {
            return accessor.wildupdate$getExperienceReward(accessor.wildupdate$getLastHurtByPlayer());
        } catch (NullPointerException e) {
            return 0;
        }
    }

    @SubscribeEvent
    public void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntityLiving().getPersistentData().getBoolean(EXPERIENCE_CONSUMED)) {
            event.setCanceled(true);
        }
    }

    @Nullable
    private static SculkCatalystBlockEntity findCatalyst(ServerLevel level, BlockPos deathPos) {
        int r = SculkCatalystBlockEntity.LISTENER_RANGE;
        SculkCatalystBlockEntity nearest = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos check : BlockPos.betweenClosed(deathPos.offset(-r, -r, -r), deathPos.offset(r, r, r))) {
            double distance = check.distSqr(deathPos);
            if (distance <= r * r && distance < bestDist && level.getBlockState(check).is(ModBlocks.SCULK_CATALYST.get())
                    && level.getBlockEntity(check) instanceof SculkCatalystBlockEntity catalyst) {
                nearest = catalyst;
                bestDist = distance;
            }
        }
        return nearest;
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getState().is(Blocks.SCULK_SENSOR)) {
            int silk = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, event.getPlayer().getMainHandItem());
            event.setExpToDrop(silk == 0 ? 5 : 0);
        }
    }
}

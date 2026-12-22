package fr.frostbreker.wildupdate.event;

import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.block.SculkCatalystTileEntity;
import fr.frostbreker.wildupdate.block.SculkSensorTileEntity;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.NoteBlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class WildSculkEvents {
    private static void postVibration(ServerWorld level, WildGameEvent event, BlockPos pos, Entity source, BlockState state) {
        if (source instanceof WardenEntity) {
            return;
        }
        GameEventDispatcher.post(level, event, pos, source, state);
        if (event.getVibrationFrequency() > 0) {
            if (source != null && source.isSteppingCarefully() && WildGameEvents.IGNORE_VIBRATIONS_SNEAKING.contains(event)) {
                return;
            }
            for (WardenEntity warden : level.getEntitiesOfClass(WardenEntity.class, new AxisAlignedBB(pos).inflate(16.0D))) {
                if (warden != source && !(source == null && warden.blockPosition().closerThan(pos, 3.0D))
                        && !SculkSensorTileEntity.isOccludedByWool(level, pos, warden.blockPosition())) {
                    warden.onVibrationHeard(pos, source);
                }
            }
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (!(entity.level instanceof ServerWorld)) {
            return;
        }
        ServerWorld level = (ServerWorld) entity.level;
        BlockPos deathPos = entity.blockPosition();
        postVibration(level, WildGameEvents.ENTITY_DIE, deathPos, entity, null);
        // Killed by a player: onLivingExperienceDrop has the real amount.
        if (!(entity.getKillCredit() instanceof PlayerEntity) && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            int xp = entity.isBaby() ? 0 : (entity instanceof IMob ? 5 : entity instanceof AnimalEntity ? 2 : 0);
            feedCatalyst(level, deathPos, xp);
        }
    }

    /**
     * 1.19 sculk catalyst: the experience of a mob that dies within 8 blocks feeds the catalyst instead of dropping
     * as orbs. The drop event carries the real amount and fires only when experience would drop (killed by a player).
     */
    @SubscribeEvent
    public void onLivingExperienceDrop(net.minecraftforge.event.entity.living.LivingExperienceDropEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (!(entity.level instanceof ServerWorld)) {
            return;
        }
        ServerWorld level = (ServerWorld) entity.level;
        if (feedCatalyst(level, entity.blockPosition(), event.getDroppedExperience())) {
            event.setCanceled(true);
            if (event.getAttackingPlayer() instanceof ServerPlayerEntity) {
                fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.KILL_MOB_NEAR_SCULK_CATALYST
                        .trigger((ServerPlayerEntity) event.getAttackingPlayer());
            }
        }
    }

    private static boolean feedCatalyst(ServerWorld level, BlockPos deathPos, int xp) {
        if (xp <= 0) {
            return false;
        }
        int r = SculkCatalystTileEntity.LISTENER_RANGE;
        SculkCatalystTileEntity nearest = null;
        double bestDistSq = Double.MAX_VALUE;
        for (BlockPos check : BlockPos.betweenClosed(deathPos.offset(-r, -r, -r), deathPos.offset(r, r, r))) {
            double dSq = check.distSqr(deathPos);
            if (dSq <= r * r && dSq < bestDistSq) {
                TileEntity te = level.getBlockEntity(check);
                if (te instanceof SculkCatalystTileEntity) {
                    nearest = (SculkCatalystTileEntity) te;
                    bestDistSq = dSq;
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
        if (event.getWorld() instanceof ServerWorld) {
            postVibration((ServerWorld) event.getWorld(), WildGameEvents.BLOCK_DESTROY,
                    event.getPos(), event.getPlayer(), event.getState());
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getWorld() instanceof ServerWorld) {
            postVibration((ServerWorld) event.getWorld(), WildGameEvents.BLOCK_PLACE,
                    event.getPos(), event.getEntity(), event.getPlacedBlock());
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.level instanceof ServerWorld) {
            postVibration((ServerWorld) entity.level, WildGameEvents.ENTITY_DAMAGE,
                    entity.blockPosition(), entity, null);
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (event.getDistance() >= 2.0F && entity.level instanceof ServerWorld) {
            postVibration((ServerWorld) entity.level, WildGameEvents.HIT_GROUND,
                    entity.blockPosition(), entity, null);
        }
    }

    @SubscribeEvent
    public void onProjectileImpact(ProjectileImpactEvent event) {
        Entity proj = event.getEntity();
        if (proj.level instanceof ServerWorld) {
            postVibration((ServerWorld) proj.level, WildGameEvents.PROJECTILE_LAND,
                    proj.blockPosition(), proj, null);
        }
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getWorld() instanceof ServerWorld) {
            BlockPos pos = new BlockPos(event.getExplosion().getPosition());
            postVibration((ServerWorld) event.getWorld(), WildGameEvents.EXPLODE,
                    pos, event.getExplosion().getSourceMob(), null);
        }
    }

    @SubscribeEvent
    public void onNoteBlock(NoteBlockEvent.Play event) {
        if (event.getWorld() instanceof ServerWorld) {
            postVibration((ServerWorld) event.getWorld(), WildGameEvents.NOTE_BLOCK_PLAY,
                    event.getPos(), null, event.getState());
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayerEntity) {
            ServerPlayerEntity sp = (ServerPlayerEntity) event.player;
            WardenSpawnTracker.tickPlayer(sp);
            // Emit periodic STEP vibrations when moving on ground and not sneaking
            if (sp.tickCount % 8 == 0 && sp.isOnGround() && sp.level instanceof ServerWorld) {
                double dx = sp.getX() - sp.xOld;
                double dz = sp.getZ() - sp.zOld;
                if (dx * dx + dz * dz > 0.005D) {
                    if (!sp.isSteppingCarefully()) {
                        postVibration((ServerWorld) sp.level, WildGameEvents.STEP, sp.blockPosition(), sp, null);
                    } else if (sp.tickCount % 32 == 0) {
                        ServerWorld sw = (ServerWorld) sp.level;
                        if (!sw.getEntitiesOfClass(WardenEntity.class, sp.getBoundingBox().inflate(16.0D)).isEmpty()) {
                            fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.AVOID_VIBRATION.trigger(sp);
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        WardenSpawnTracker.copyOnClone(event.getOriginal(), event.getPlayer());
    }
}

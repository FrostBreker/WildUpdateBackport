package fr.frostbreker.wildupdate.event;

import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.block.BlockSculkCatalyst;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.NoteBlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.function.BiConsumer;

public class WildSculkEvents {
    public static BiConsumer<WorldServer, Object[]> WARDEN_VIBRATION_HOOK = (w, args) -> {};

    private static void post(WorldServer world, WildGameEvent event, BlockPos pos, @Nullable Entity source, @Nullable IBlockState state) {
        GameEventDispatcher.post(world, event, pos, source, state);
        if (event.getVibrationFrequency() > 0) {
            if (source != null && source.isSneaking() && WildGameEvents.IGNORE_VIBRATIONS_SNEAKING.contains(event)) return;
            WARDEN_VIBRATION_HOOK.accept(world, new Object[]{pos, source});
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity.world instanceof WorldServer)) return;
        WorldServer world = (WorldServer) entity.world;
        BlockPos deathPos = entity.getPosition();
        post(world, WildGameEvents.ENTITY_DIE, deathPos, entity, null);

        // Killed by a player: onLivingExperienceDrop has the real amount.
        if (!(entity.getAttackingEntity() instanceof EntityPlayer) && world.getGameRules().getBoolean("doMobLoot")) {
            int xp = entity.isChild() ? 0 : (entity instanceof IMob ? 5 : entity instanceof EntityAnimal ? 2 : 0);
            feedCatalyst(world, deathPos, xp);
        }
    }

    /**
     * 1.19 sculk catalyst: the experience of a mob that dies within 8 blocks feeds the catalyst instead of dropping
     * as orbs. This event fires only when experience would drop (killed by a player).
     */
    @SubscribeEvent
    public void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world instanceof WorldServer
                && feedCatalyst((WorldServer) entity.world, entity.getPosition(), event.getDroppedExperience())) {
            event.setCanceled(true);
        }
    }

    private static boolean feedCatalyst(WorldServer world, BlockPos deathPos, int xp) {
        if (xp <= 0) return false;
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.getAllInBox(deathPos.add(-8, -8, -8), deathPos.add(8, 8, 8))) {
            double d = p.distanceSq(deathPos);
            if (d <= 64.0D && d < best && world.getBlockState(p).getBlock() == ModBlocks.SCULK_CATALYST) {
                nearest = p.toImmutable();
                best = d;
            }
        }
        if (nearest == null) return false;
        BlockSculkCatalyst.bloomAndSpread(world, nearest, deathPos, xp);
        return true;
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getWorld() instanceof WorldServer) {
            post((WorldServer) event.getWorld(), WildGameEvents.BLOCK_DESTROY, event.getPos(), event.getPlayer(), event.getState());
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.PlaceEvent event) {
        if (event.getWorld() instanceof WorldServer) {
            post((WorldServer) event.getWorld(), WildGameEvents.BLOCK_PLACE, event.getPos(), event.getPlayer(), event.getPlacedBlock());
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntityLiving().world instanceof WorldServer) {
            post((WorldServer) event.getEntityLiving().world, WildGameEvents.ENTITY_DAMAGE,
                    event.getEntityLiving().getPosition(), event.getEntityLiving(), null);
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        if (event.getDistance() >= 2.0F && event.getEntityLiving().world instanceof WorldServer) {
            post((WorldServer) event.getEntityLiving().world, WildGameEvents.HIT_GROUND,
                    event.getEntityLiving().getPosition(), event.getEntityLiving(), null);
        }
    }

    @SubscribeEvent
    public void onProjectile(ProjectileImpactEvent event) {
        if (event.getEntity().world instanceof WorldServer) {
            post((WorldServer) event.getEntity().world, WildGameEvents.PROJECTILE_LAND,
                    event.getEntity().getPosition(), event.getEntity(), null);
        }
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getWorld() instanceof WorldServer) {
            post((WorldServer) event.getWorld(), WildGameEvents.EXPLODE,
                    new BlockPos(event.getExplosion().getPosition()), event.getExplosion().getExplosivePlacedBy(), null);
        }
    }

    @SubscribeEvent
    public void onNoteBlock(NoteBlockEvent.Play event) {
        if (event.getWorld() instanceof WorldServer) {
            post((WorldServer) event.getWorld(), WildGameEvents.NOTE_BLOCK_PLAY, event.getPos(), null, event.getState());
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP) {
            EntityPlayerMP sp = (EntityPlayerMP) event.player;
            WardenSpawnTracker.tickPlayer(sp);
            if (sp.ticksExisted % 8 == 0 && sp.onGround && !sp.isSneaking() && sp.world instanceof WorldServer) {
                double dx = sp.posX - sp.prevPosX;
                double dz = sp.posZ - sp.prevPosZ;
                if (dx * dx + dz * dz > 0.005D) {
                    post((WorldServer) sp.world, WildGameEvents.STEP, sp.getPosition(), sp, null);
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        WardenSpawnTracker.copyOnClone(event.getOriginal(), event.getEntityPlayer());
    }
}

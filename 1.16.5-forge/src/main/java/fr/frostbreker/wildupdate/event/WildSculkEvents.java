package fr.frostbreker.wildupdate.event;

import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import fr.frostbreker.wildupdate.block.SculkCatalystTileEntity;
import fr.frostbreker.wildupdate.mixin.LivingEntityAccessor;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.entity.item.minecart.AbstractMinecartEntity;
import net.minecraft.entity.item.minecart.ContainerMinecartEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.Item;
import net.minecraft.item.PotionItem;
import net.minecraft.tileentity.BarrelTileEntity;
import net.minecraft.tileentity.ChestTileEntity;
import net.minecraft.tileentity.EnderChestTileEntity;
import net.minecraft.tileentity.ShulkerBoxTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorld;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.NoteBlockEvent;
import net.minecraftforge.event.world.PistonEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/** The vibrations that a Forge event can tell; the mixins and {@code WorldVibrations} give the others. */
public class WildSculkEvents {
    private static final String EXPERIENCE_CONSUMED = "wildupdate:experience_consumed";
    /** The block or the entity whose container a player has open. */
    private final Map<PlayerEntity, BlockPos> lastUsed = new WeakHashMap<>();
    private final Map<PlayerEntity, BlockPos> openContainers = new WeakHashMap<>();

    private static void post(IWorld level, WildGameEvent event, BlockPos pos, @Nullable Entity cause, @Nullable BlockState state) {
        if (level instanceof ServerWorld) {
            Vibrations.post((ServerWorld) level, event, pos, cause, state);
        }
    }

    private static void post(WildGameEvent event, Entity entity) {
        post(entity.level, event, entity.blockPosition(), entity, null);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.world instanceof ServerWorld) {
            Vibrations.tick((ServerWorld) event.world);
        }
    }

    @SubscribeEvent
    public void onServerStopped(FMLServerStoppedEvent event) {
        Vibrations.clear();
        this.lastUsed.clear();
        this.openContainers.clear();
    }

    // --- blocks -----------------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        post(event.getWorld(), WildGameEvents.BLOCK_DESTROY, event.getPos(), event.getPlayer(), event.getState());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        post(event.getWorld(), WildGameEvents.BLOCK_PLACE, event.getPos(), event.getEntity(), event.getPlacedBlock());
    }

    @SubscribeEvent
    public void onNoteBlock(NoteBlockEvent.Play event) {
        post(event.getWorld(), WildGameEvents.NOTE_BLOCK_PLAY, event.getPos(), null, event.getState());
    }

    @SubscribeEvent
    public void onPiston(PistonEvent.Post event) {
        post(event.getWorld(), event.getPistonMoveType() == PistonEvent.PistonMoveType.EXTEND
                ? WildGameEvents.PISTON_EXTEND : WildGameEvents.PISTON_CONTRACT, event.getPos(), null, null);
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        post(event.getWorld(), WildGameEvents.EXPLODE, new BlockPos(event.getExplosion().getPosition()),
                event.getExplosion().getSourceMob(), null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getPlayer() instanceof ServerPlayerEntity) {
            this.lastUsed.put(event.getPlayer(), event.getPos());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getPlayer() instanceof ServerPlayerEntity && event.getTarget() instanceof ContainerMinecartEntity) {
            this.lastUsed.put(event.getPlayer(), event.getTarget().blockPosition());
        }
    }

    @SubscribeEvent
    public void onOpenContainer(PlayerContainerEvent.Open event) {
        BlockPos pos = this.lastUsed.remove(event.getPlayer());
        World level = event.getPlayer().level;
        if (pos != null && hasLid(level, pos)) {
            this.openContainers.put(event.getPlayer(), pos);
            post(level, WildGameEvents.CONTAINER_OPEN, pos, event.getPlayer(), null);
        }
    }

    @SubscribeEvent
    public void onCloseContainer(PlayerContainerEvent.Close event) {
        BlockPos pos = this.openContainers.remove(event.getPlayer());
        if (pos != null) {
            post(event.getPlayer().level, WildGameEvents.CONTAINER_CLOSE, pos, event.getPlayer(), null);
        }
    }

    private static boolean hasLid(World level, BlockPos pos) {
        TileEntity te = level.getBlockEntity(pos);
        return te instanceof ChestTileEntity || te instanceof BarrelTileEntity || te instanceof EnderChestTileEntity
                || te instanceof ShulkerBoxTileEntity
                || !level.getEntitiesOfClass(ContainerMinecartEntity.class, new net.minecraft.util.math.AxisAlignedBB(pos)).isEmpty();
    }

    // --- entities ---------------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingHurt(LivingHurtEvent event) {
        post(WildGameEvents.ENTITY_DAMAGE, event.getEntityLiving());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onAttack(AttackEntityEvent event) {
        Entity target = event.getTarget();
        if (target instanceof BoatEntity || target instanceof AbstractMinecartEntity || target instanceof ArmorStandEntity) {
            post(target.level, WildGameEvents.ENTITY_DAMAGE, target.blockPosition(), event.getPlayer(), null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onProjectileImpact(ProjectileImpactEvent event) {
        post(WildGameEvents.PROJECTILE_LAND, event.getEntity());
    }

    /** Lowest priority: the teleport did happen. The entity is still at its former place. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTeleport(EntityTeleportEvent event) {
        if (event instanceof EntityTeleportEvent.EnderEntity || event instanceof EntityTeleportEvent.ChorusFruit) {
            post(WildGameEvents.TELEPORT, event.getEntity());
        }
    }

    @SubscribeEvent
    public void onEquip(LivingEquipmentChangeEvent event) {
        if (event.getSlot().getType() == EquipmentSlotType.Group.ARMOR && event.getEntityLiving().tickCount > 1
                && !event.getTo().isEmpty() && event.getTo().getItem() != event.getFrom().getItem()) {
            post(WildGameEvents.EQUIP, event.getEntityLiving());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getItemStack().getItem() instanceof FishingRodItem) {
            post(event.getPlayer().fishing == null ? WildGameEvents.ITEM_INTERACT_START : WildGameEvents.ITEM_INTERACT_FINISH, event.getPlayer());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onItemUseStart(LivingEntityUseItemEvent.Start event) {
        if (event.getDuration() > 0) {
            post(WildGameEvents.ITEM_INTERACT_START, event.getEntityLiving());
        }
    }

    @SubscribeEvent
    public void onItemUseStop(LivingEntityUseItemEvent.Stop event) {
        post(WildGameEvents.ITEM_INTERACT_FINISH, event.getEntityLiving());
    }

    @SubscribeEvent
    public void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        Item item = event.getItem().getItem();
        if (item.isEdible()) {
            post(WildGameEvents.EAT, event.getEntityLiving());
        } else if (item instanceof PotionItem) {
            post(WildGameEvents.DRINK, event.getEntityLiving());
        }
        post(WildGameEvents.ITEM_INTERACT_FINISH, event.getEntityLiving());
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity player = (ServerPlayerEntity) event.player;
        WardenSpawnTracker.tickPlayer(player);
        if (player.isFallFlying() && player.getFallFlyingTicks() % 10 == 9) {
            post(WildGameEvents.ELYTRA_GLIDE, player);
        }
        // A creeping player makes no step at all, so nobody else notices the silence.
        if (player.tickCount % 32 == 0 && player.isOnGround() && player.isSteppingCarefully()) {
            double dx = player.getX() - player.xOld;
            double dz = player.getZ() - player.zOld;
            if (dx * dx + dz * dz > 0.0005D) {
                Vibrations.rewardSilence(player.getLevel(), player.blockPosition(), player);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        WardenSpawnTracker.copyOnClone(event.getOriginal(), event.getPlayer());
    }

    // --- catalyst ---------------------------------------------------------------------------------------------

    /**
     * A catalyst within 8 blocks takes the experience of every death, with or without a player, and blooms even for a
     * mob that has none to give. A mob dies before it drops its experience, so the drop is cancelled below.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (!(entity.level instanceof ServerWorld)) {
            return;
        }
        ServerWorld level = (ServerWorld) entity.level;
        post(WildGameEvents.ENTITY_DIE, entity);
        SculkCatalystTileEntity catalyst = findCatalyst(level, entity.blockPosition());
        if (catalyst == null) {
            return;
        }
        LivingEntityAccessor accessor = (LivingEntityAccessor) entity;
        int xp = accessor.wildupdate$shouldDropExperience() ? getExperience(accessor) : 0;
        catalyst.onEntityDieNearby(level, new BlockPos(entity.getX(), entity.getY() + 0.5D, entity.getZ()), xp);
        entity.getPersistentData().putBoolean(EXPERIENCE_CONSUMED, true);
        if (xp > 0 && entity.getLastHurtByMob() instanceof ServerPlayerEntity) {
            ModCriteriaTriggers.KILL_MOB_NEAR_SCULK_CATALYST.trigger((ServerPlayerEntity) entity.getLastHurtByMob());
        }
    }

    /** What a player would get out of this mob; players and mobs of other mods may read the killer. */
    private static int getExperience(LivingEntityAccessor accessor) {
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
    private static SculkCatalystTileEntity findCatalyst(ServerWorld level, BlockPos deathPos) {
        int r = SculkCatalystTileEntity.LISTENER_RANGE;
        SculkCatalystTileEntity nearest = null;
        double bestDist = Double.MAX_VALUE;
        for (int cx = deathPos.getX() - r >> 4; cx <= deathPos.getX() + r >> 4; cx++) {
            for (int cz = deathPos.getZ() - r >> 4; cz <= deathPos.getZ() + r >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                for (TileEntity te : level.getChunk(cx, cz).getBlockEntities().values()) {
                    double distance = Vibrations.distanceSqr(te.getBlockPos(), deathPos);
                    if (te instanceof SculkCatalystTileEntity && !te.isRemoved() && distance <= r * r && distance < bestDist) {
                        nearest = (SculkCatalystTileEntity) te;
                        bestDist = distance;
                    }
                }
            }
        }
        return nearest;
    }
}

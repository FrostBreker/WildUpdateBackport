package fr.frostbreker.wildupdate.event;

import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.advancement.WildAdvancements;
import fr.frostbreker.wildupdate.sculk.MotionVibrations;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import fr.frostbreker.wildupdate.sculk.WorldVibrations;
import fr.frostbreker.wildupdate.tileentity.TileSculkCatalyst;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucketMilk;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemPotion;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityEnderChest;
import net.minecraft.tileentity.TileEntityShulkerBox;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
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
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/** The vibrations that a Forge event can tell; {@link WorldVibrations} and {@link MotionVibrations} give the others. */
public class WildSculkEvents {
    private static final String EXPERIENCE_CONSUMED = "wildupdate:experience_consumed";
    private static final Method GET_EXPERIENCE = ObfuscationReflectionHelper.findMethod(EntityLivingBase.class, "func_70693_a", int.class, EntityPlayer.class);
    private static final Method CAN_DROP_LOOT = ObfuscationReflectionHelper.findMethod(EntityLivingBase.class, "func_146066_aG", boolean.class);

    /** The block or the entity whose container a player has open. */
    private final Map<EntityPlayer, BlockPos> lastUsed = new WeakHashMap<>();
    private final Map<EntityPlayer, BlockPos> openContainers = new WeakHashMap<>();

    private static void post(World world, WildGameEvent event, BlockPos pos, @Nullable Entity cause, @Nullable IBlockState state) {
        if (world instanceof WorldServer) {
            Vibrations.post((WorldServer) world, event, pos, cause, state);
        }
    }

    private static void post(WildGameEvent event, Entity entity) {
        post(entity.world, event, new BlockPos(entity.posX, entity.posY, entity.posZ), entity, null);
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.getWorld() instanceof WorldServer) {
            event.getWorld().addEventListener(new WorldVibrations((WorldServer) event.getWorld()));
        }
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld() instanceof WorldServer) {
            Vibrations.clear((WorldServer) event.getWorld());
            this.lastUsed.clear();
            this.openContainers.clear();
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.world instanceof WorldServer) {
            MotionVibrations.tick((WorldServer) event.world);
            Vibrations.tick((WorldServer) event.world);
        }
        // Packets of the players come between two ticks: a cause never outlives its tick.
        WorldVibrations.setActor(null);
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
    public void onExplosion(ExplosionEvent.Detonate event) {
        post(event.getWorld(), WildGameEvents.EXPLODE, new BlockPos(event.getExplosion().getPosition()),
                event.getExplosion().getExplosivePlacedBy(), null);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP) {
            WorldVibrations.setActor(event.getEntityPlayer());
            this.lastUsed.put(event.getEntityPlayer(), event.getPos());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onUseEntity(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP) {
            WorldVibrations.setActor(event.getEntityPlayer());
            if (event.getTarget() instanceof EntityMinecartContainer) {
                this.lastUsed.put(event.getEntityPlayer(), new BlockPos(event.getTarget()));
            }
        }
    }

    @SubscribeEvent
    public void onOpenContainer(PlayerContainerEvent.Open event) {
        EntityPlayer player = event.getEntityPlayer();
        BlockPos pos = this.lastUsed.remove(player);
        if (pos != null && hasLid(player.world, pos)) {
            this.openContainers.put(player, pos);
            post(player.world, WildGameEvents.CONTAINER_OPEN, pos, player, null);
        }
    }

    @SubscribeEvent
    public void onCloseContainer(PlayerContainerEvent.Close event) {
        BlockPos pos = this.openContainers.remove(event.getEntityPlayer());
        if (pos != null) {
            post(event.getEntityPlayer().world, WildGameEvents.CONTAINER_CLOSE, pos, event.getEntityPlayer(), null);
        }
    }

    private static boolean hasLid(World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof TileEntityChest || tile instanceof TileEntityEnderChest || tile instanceof TileEntityShulkerBox
                || !world.getEntitiesWithinAABB(EntityMinecartContainer.class, new AxisAlignedBB(pos)).isEmpty();
    }

    // --- entities ---------------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingHurt(LivingHurtEvent event) {
        post(WildGameEvents.ENTITY_DAMAGE, event.getEntityLiving());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onAttack(AttackEntityEvent event) {
        Entity target = event.getTarget();
        if (target instanceof EntityBoat || target instanceof EntityMinecart || target instanceof EntityArmorStand) {
            post(target.world, WildGameEvents.ENTITY_DAMAGE, new BlockPos(target), event.getEntityPlayer(), null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onProjectileImpact(ProjectileImpactEvent event) {
        post(WildGameEvents.PROJECTILE_LAND, event.getEntity());
    }

    /** Lowest priority: the teleport did happen. The entity is still at its former place. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTeleport(EnderTeleportEvent event) {
        post(WildGameEvents.TELEPORT, event.getEntity());
    }

    @SubscribeEvent
    public void onEquip(LivingEquipmentChangeEvent event) {
        if (event.getSlot().getSlotType() == EntityEquipmentSlot.Type.ARMOR && event.getEntityLiving().ticksExisted > 1
                && !event.getTo().isEmpty() && event.getTo().getItem() != event.getFrom().getItem()) {
            post(WildGameEvents.EQUIP, event.getEntityLiving());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onUseItem(PlayerInteractEvent.RightClickItem event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player instanceof EntityPlayerMP) {
            WorldVibrations.setActor(player);
        }
        if (event.getItemStack().getItem() instanceof ItemFishingRod) {
            post(player.fishEntity == null ? WildGameEvents.ITEM_INTERACT_START : WildGameEvents.ITEM_INTERACT_FINISH, player);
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
        if (item == Items.CHORUS_FRUIT) {
            post(WildGameEvents.TELEPORT, event.getEntityLiving());
        }
        if (item instanceof ItemFood) {
            post(WildGameEvents.EAT, event.getEntityLiving());
        } else if (item instanceof ItemPotion || item instanceof ItemBucketMilk) {
            post(WildGameEvents.DRINK, event.getEntityLiving());
        }
        post(WildGameEvents.ITEM_INTERACT_FINISH, event.getEntityLiving());
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        WardenSpawnTracker.tickPlayer(player);
        if (player.isElytraFlying() && player.getTicksElytraFlying() % 10 == 9) {
            post(WildGameEvents.ELYTRA_GLIDE, player);
        }
        // A sneaking player makes no step at all, so nobody else notices the silence.
        if (player.ticksExisted % 32 == 0 && player.onGround && player.isSneaking()) {
            double dx = player.posX - player.lastTickPosX;
            double dz = player.posZ - player.lastTickPosZ;
            if (dx * dx + dz * dz > 0.0005D) {
                Vibrations.rewardSilence(player.getServerWorld(), new BlockPos(player), player);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        WardenSpawnTracker.copyOnClone(event.getOriginal(), event.getEntityPlayer());
    }

    // --- catalyst ---------------------------------------------------------------------------------------------

    /**
     * A catalyst within 8 blocks takes the experience of every death, with or without a player, and blooms even for a
     * mob that has none to give. A mob dies before it drops its experience, so the drop is cancelled below.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingDeath(LivingDeathEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity.world instanceof WorldServer)) {
            return;
        }
        post(WildGameEvents.ENTITY_DIE, entity);
        TileSculkCatalyst catalyst = findCatalyst((WorldServer) entity.world, new BlockPos(entity));
        if (catalyst == null) {
            return;
        }
        Entity killer = event.getSource().getTrueSource();
        int experience = getExperience(entity, killer instanceof EntityPlayer ? (EntityPlayer) killer : null);
        catalyst.onEntityDieNearby(new BlockPos(entity.posX, entity.posY + 0.5D, entity.posZ), experience);
        entity.getEntityData().setBoolean(EXPERIENCE_CONSUMED, true);
        if (experience > 0 && killer instanceof EntityPlayerMP) {
            WildAdvancements.KILL_MOB_NEAR_SCULK_CATALYST.trigger((EntityPlayerMP) killer);
        }
    }

    /** What a player would get out of this mob; players and mobs of other mods may read the killer. */
    private static int getExperience(EntityLivingBase entity, @Nullable EntityPlayer killer) {
        try {
            return entity instanceof EntityPlayer || (Boolean) CAN_DROP_LOOT.invoke(entity) ? (Integer) GET_EXPERIENCE.invoke(entity, killer) : 0;
        } catch (InvocationTargetException | IllegalAccessException e) {
            return 0;
        }
    }

    @SubscribeEvent
    public void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntityLiving().getEntityData().getBoolean(EXPERIENCE_CONSUMED)) {
            event.setCanceled(true);
        }
    }

    @Nullable
    private static TileSculkCatalyst findCatalyst(WorldServer world, BlockPos deathPos) {
        int r = TileSculkCatalyst.LISTENER_RANGE;
        TileSculkCatalyst nearest = null;
        double best = r * r;
        for (int cx = deathPos.getX() - r >> 4; cx <= deathPos.getX() + r >> 4; cx++) {
            for (int cz = deathPos.getZ() - r >> 4; cz <= deathPos.getZ() + r >> 4; cz++) {
                if (!world.getChunkProvider().chunkExists(cx, cz)) {
                    continue;
                }
                for (TileEntity tile : world.getChunk(cx, cz).getTileEntityMap().values()) {
                    double distance = tile.getPos().distanceSq(deathPos);
                    if (tile instanceof TileSculkCatalyst && !tile.isInvalid() && (nearest == null ? distance <= best : distance < best)) {
                        nearest = (TileSculkCatalyst) tile;
                        best = distance;
                    }
                }
            }
        }
        return nearest;
    }
}

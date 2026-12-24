package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockCake;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockDaylightDetector;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityEnderCrystal;
import net.minecraft.entity.item.EntityEnderEye;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * Finds the game events of 1.19 in what 1.12 tells the listeners of a world: changed blocks, sounds and added entities.
 * While a player uses an item or a block, that player is the cause.
 */
public final class WorldVibrations implements IWorldEventListener {
    /** The numbers of {@code World.playEvent}. */
    private static final int DISPENSER_IS_EMPTY = 1001;
    private static final int BLOCK_BREAKS = 2001;

    @Nullable
    private static EntityPlayer actor;

    private final WorldServer world;

    public WorldVibrations(WorldServer world) {
        this.world = world;
    }

    public static void setActor(@Nullable EntityPlayer player) {
        actor = player;
    }

    @Override
    public void notifyBlockUpdate(World world, BlockPos pos, IBlockState before, IBlockState after, int flags) {
        if (before == after) {
            return;
        }
        WildGameEvent event = before.getBlock() == after.getBlock() ? changeOf(before, after) : replacementOf(before, after);
        if (event != null) {
            Vibrations.post(this.world, event, pos.toImmutable(), actor, null);
        }
    }

    /** The same block in another state. */
    @Nullable
    private static WildGameEvent changeOf(IBlockState before, IBlockState after) {
        Block block = after.getBlock();
        if (block instanceof BlockDoor) {
            // The lower half holds this value.
            return after.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.UPPER ? null : openOrClose(before, after, BlockDoor.OPEN);
        }
        if (block instanceof BlockTrapDoor) {
            return openOrClose(before, after, BlockTrapDoor.OPEN);
        }
        if (block instanceof BlockFenceGate) {
            return openOrClose(before, after, BlockFenceGate.OPEN);
        }
        if (block instanceof BlockButton) {
            return onOrOff(before.getValue(BlockButton.POWERED), after.getValue(BlockButton.POWERED));
        }
        if (block instanceof BlockLever) {
            return onOrOff(before.getValue(BlockLever.POWERED), after.getValue(BlockLever.POWERED));
        }
        if (block instanceof BlockBasePressurePlate) {
            return onOrOff(block.getMetaFromState(before) > 0, block.getMetaFromState(after) > 0);
        }
        if (block instanceof BlockTripWireHook) {
            if (differs(before, after, BlockTripWireHook.ATTACHED)) {
                return after.getValue(BlockTripWireHook.ATTACHED) ? WildGameEvents.BLOCK_ATTACH : WildGameEvents.BLOCK_DETACH;
            }
            return onOrOff(before.getValue(BlockTripWireHook.POWERED), after.getValue(BlockTripWireHook.POWERED));
        }
        if (block instanceof BlockCake) {
            return WildGameEvents.EAT;
        }
        if (block instanceof BlockCauldron) {
            return after.getValue(BlockCauldron.LEVEL) > before.getValue(BlockCauldron.LEVEL) ? WildGameEvents.FLUID_PLACE : WildGameEvents.FLUID_PICKUP;
        }
        return block instanceof BlockJukebox ? WildGameEvents.BLOCK_CHANGE : null;
    }

    /** Another block, by the hand of a player: a tool, a bucket. Placed blocks have their own event. */
    @Nullable
    private static WildGameEvent replacementOf(IBlockState before, IBlockState after) {
        if (before.getBlock() instanceof BlockDaylightDetector && after.getBlock() instanceof BlockDaylightDetector) {
            return WildGameEvents.BLOCK_CHANGE;
        }
        if (actor == null) {
            return null;
        }
        if (actor.getHeldItemMainhand().getItem() instanceof ItemBucket || isWaterOrLavaBucket(actor)) {
            boolean had = isSource(before);
            boolean has = isSource(after);
            return had == has ? null : has ? WildGameEvents.FLUID_PLACE : WildGameEvents.FLUID_PICKUP;
        }
        if (after.getBlock() instanceof BlockFire) {
            return WildGameEvents.BLOCK_PLACE;
        }
        return before.getMaterial().isReplaceable() || after.getMaterial().isReplaceable() ? null : WildGameEvents.BLOCK_CHANGE;
    }

    private static boolean isWaterOrLavaBucket(EntityPlayer player) {
        Item off = player.getHeldItemOffhand().getItem();
        return off instanceof ItemBucket;
    }

    private static boolean isSource(IBlockState state) {
        return state.getBlock() instanceof BlockLiquid && state.getValue(BlockLiquid.LEVEL) == 0;
    }

    private static boolean differs(IBlockState before, IBlockState after, IProperty<?> property) {
        return !before.getValue(property).equals(after.getValue(property));
    }

    @Nullable
    private static WildGameEvent openOrClose(IBlockState before, IBlockState after, IProperty<Boolean> open) {
        if (!differs(before, after, open)) {
            return null;
        }
        return after.getValue(open) ? WildGameEvents.BLOCK_OPEN : WildGameEvents.BLOCK_CLOSE;
    }

    @Nullable
    private static WildGameEvent onOrOff(boolean before, boolean after) {
        return before == after ? null : after ? WildGameEvents.BLOCK_ACTIVATE : WildGameEvents.BLOCK_DEACTIVATE;
    }

    /** An entity that was not there before; the ones that a chunk loads also come here, on their first tick. */
    @Override
    public void onEntityAdded(Entity entity) {
        if (Vibrations.isProjectile(entity)) {
            if (entity.ticksExisted == 0) {
                Entity owner = Vibrations.ownerOf(entity);
                this.post(WildGameEvents.PROJECTILE_SHOOT, entity, owner == null ? entity : owner);
            }
        } else if (entity instanceof EntityEnderEye || entity instanceof EntityFireworkRocket) {
            this.post(WildGameEvents.PROJECTILE_SHOOT, entity, actor);
        } else if (entity instanceof EntityTNTPrimed) {
            this.post(WildGameEvents.PRIME_FUSE, entity, ((EntityTNTPrimed) entity).getTntPlacedBy());
        } else if (actor != null && (entity instanceof EntityArmorStand || entity instanceof EntityBoat || entity instanceof EntityHanging
                || entity instanceof EntityMinecart || entity instanceof EntityEnderCrystal || entity instanceof EntityLiving)) {
            this.post(WildGameEvents.ENTITY_PLACE, entity, actor);
        }
    }

    /** Lightning is not a normal entity of the world: its thunder tells where it strikes. */
    @Override
    public void onEntityRemoved(Entity entity) {
        if (entity instanceof EntityFireworkRocket) {
            this.post(WildGameEvents.EXPLODE, entity, null);
        }
    }

    private void post(WildGameEvent event, Entity at, @Nullable Entity cause) {
        Vibrations.post(this.world, event, new BlockPos(at.posX, at.posY, at.posZ), cause, null);
    }

    @Override
    public void playSoundToAllNearExcept(@Nullable EntityPlayer player, SoundEvent sound, SoundCategory category, double x, double y, double z, float volume, float pitch) {
        if (sound == SoundEvents.BLOCK_PISTON_EXTEND || sound == SoundEvents.BLOCK_PISTON_CONTRACT) {
            Vibrations.post(this.world, sound == SoundEvents.BLOCK_PISTON_EXTEND ? WildGameEvents.PISTON_EXTEND : WildGameEvents.PISTON_CONTRACT,
                    new BlockPos(x, y, z), null, null);
        } else if (sound == SoundEvents.ENTITY_CREEPER_PRIMED) {
            this.postFrom(EntityCreeper.class, WildGameEvents.PRIME_FUSE, x, y, z);
        } else if (sound == SoundEvents.ENTITY_WOLF_SHAKE) {
            this.postFrom(EntityWolf.class, WildGameEvents.ENTITY_SHAKE, x, y, z);
        } else if (sound == SoundEvents.ENTITY_SHEEP_SHEAR || sound == SoundEvents.ENTITY_MOOSHROOM_SHEAR) {
            Vibrations.post(this.world, WildGameEvents.SHEAR, new BlockPos(x, y, z), actor, null);
        } else if (sound == SoundEvents.ENTITY_LIGHTNING_THUNDER) {
            Vibrations.post(this.world, WildGameEvents.LIGHTNING_STRIKE, new BlockPos(x, y, z), null, null);
        }
    }

    /** The mob that makes this sound. */
    private void postFrom(Class<? extends Entity> type, WildGameEvent event, double x, double y, double z) {
        List<? extends Entity> near = this.world.getEntitiesWithinAABB(type, new AxisAlignedBB(x, y, z, x, y, z).grow(0.5D));
        Vibrations.post(this.world, event, new BlockPos(x, y, z), near.isEmpty() ? null : near.get(0), null);
    }

    /** @param player the player who already heard the event, or null: a block that a player breaks has its own event */
    @Override
    public void playEvent(@Nullable EntityPlayer player, int type, BlockPos pos, int data) {
        if (type == DISPENSER_IS_EMPTY) {
            Vibrations.post(this.world, WildGameEvents.DISPENSE_FAIL, pos.toImmutable(), null, null);
        } else if (type == BLOCK_BREAKS && player == null) {
            IBlockState state = Block.getStateById(data);
            if (state.getBlock() != Blocks.AIR) {
                Vibrations.post(this.world, WildGameEvents.BLOCK_DESTROY, pos.toImmutable(), null, state);
            }
        }
    }

    @Override
    public void notifyLightSet(BlockPos pos) {
    }

    @Override
    public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2) {
    }

    @Override
    public void playRecord(SoundEvent sound, BlockPos pos) {
    }

    @Override
    public void spawnParticle(int id, boolean ignoreRange, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, int... parameters) {
    }

    @Override
    public void spawnParticle(int id, boolean ignoreRange, boolean minimize, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, int... parameters) {
    }

    @Override
    public void broadcastSound(int id, BlockPos pos, int data) {
    }

    @Override
    public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress) {
    }
}

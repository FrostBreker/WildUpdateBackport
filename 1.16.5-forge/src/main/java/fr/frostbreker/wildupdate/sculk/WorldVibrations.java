package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.frostbackport.gameevent.WildGameEvent;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import net.minecraft.block.AbstractButtonBlock;
import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CakeBlock;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.CarvedPumpkinBlock;
import net.minecraft.block.CauldronBlock;
import net.minecraft.block.DaylightDetectorBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.JukeboxBlock;
import net.minecraft.block.LecternBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.PressurePlateBlock;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.block.TrapDoorBlock;
import net.minecraft.block.TripWireHookBlock;
import net.minecraft.block.WeightedPressurePlateBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.LightningBoltEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.entity.item.EnderCrystalEntity;
import net.minecraft.entity.projectile.EyeOfEnderEntity;
import net.minecraft.entity.item.HangingEntity;
import net.minecraft.entity.item.TNTEntity;
import net.minecraft.entity.item.minecart.AbstractMinecartEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.state.Property;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.properties.DoubleBlockHalf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;

/**
 * Finds the game events of 1.19 in what 1.16.5 does: changed blocks and added entities. While a player uses an item or
 * a block, that player is the cause.
 */
public final class WorldVibrations {
    @Nullable
    private static PlayerEntity actor;

    private WorldVibrations() {
    }

    public static void setActor(@Nullable PlayerEntity player) {
        actor = player;
    }

    public static void onBlockChanged(ServerWorld level, BlockPos pos, BlockState before, BlockState after) {
        if (before == after) {
            return;
        }
        WildGameEvent event = before.getBlock() == after.getBlock() ? changeOf(before, after) : replacementOf(before, after);
        if (event != null) {
            Vibrations.post(level, event, pos.immutable(), actor, null);
        }
    }

    /** The same block in another state. */
    @Nullable
    private static WildGameEvent changeOf(BlockState before, BlockState after) {
        Block block = after.getBlock();
        if (block instanceof DoorBlock) {
            return after.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? null : openOrClose(before, after);
        }
        if (block instanceof TrapDoorBlock || block instanceof FenceGateBlock) {
            return openOrClose(before, after);
        }
        if (block instanceof AbstractButtonBlock || block instanceof LeverBlock || block instanceof PressurePlateBlock) {
            return onOrOff(before.getValue(BlockStateProperties.POWERED), after.getValue(BlockStateProperties.POWERED));
        }
        if (block instanceof WeightedPressurePlateBlock) {
            return onOrOff(before.getValue(WeightedPressurePlateBlock.POWER) > 0, after.getValue(WeightedPressurePlateBlock.POWER) > 0);
        }
        if (block instanceof TripWireHookBlock) {
            if (differs(before, after, TripWireHookBlock.ATTACHED)) {
                return after.getValue(TripWireHookBlock.ATTACHED) ? WildGameEvents.BLOCK_ATTACH : WildGameEvents.BLOCK_DETACH;
            }
            return onOrOff(before.getValue(TripWireHookBlock.POWERED), after.getValue(TripWireHookBlock.POWERED));
        }
        if (block instanceof CakeBlock) {
            return WildGameEvents.EAT;
        }
        if (block instanceof CauldronBlock) {
            return after.getValue(CauldronBlock.LEVEL) > before.getValue(CauldronBlock.LEVEL) ? WildGameEvents.FLUID_PLACE : WildGameEvents.FLUID_PICKUP;
        }
        if (block instanceof BeehiveBlock) {
            return after.getValue(BeehiveBlock.HONEY_LEVEL) > before.getValue(BeehiveBlock.HONEY_LEVEL) ? WildGameEvents.BLOCK_CHANGE
                    : differs(before, after, BeehiveBlock.HONEY_LEVEL) ? WildGameEvents.SHEAR : null;
        }
        if (block instanceof CampfireBlock && differs(before, after, CampfireBlock.LIT)
                || block instanceof LecternBlock && differs(before, after, LecternBlock.HAS_BOOK)
                || block instanceof JukeboxBlock && differs(before, after, JukeboxBlock.HAS_RECORD)
                || block instanceof DaylightDetectorBlock && differs(before, after, DaylightDetectorBlock.INVERTED)
                || block instanceof SweetBerryBushBlock) {
            return WildGameEvents.BLOCK_CHANGE;
        }
        return null;
    }

    /** Another block, by the hand of a player: a tool, a bucket, a flower for a pot. Placed blocks have their own event. */
    @Nullable
    private static WildGameEvent replacementOf(BlockState before, BlockState after) {
        if (actor == null) {
            return null;
        }
        Item main = actor.getMainHandItem().getItem();
        Item off = actor.getOffhandItem().getItem();
        if (main instanceof BucketItem || off instanceof BucketItem) {
            boolean had = before.getFluidState().isSource();
            boolean has = after.getFluidState().isSource();
            return had == has ? null : has ? WildGameEvents.FLUID_PLACE : WildGameEvents.FLUID_PICKUP;
        }
        if (after.getBlock() instanceof AbstractFireBlock) {
            return WildGameEvents.BLOCK_PLACE;
        }
        if (after.getBlock() instanceof CarvedPumpkinBlock && !before.getMaterial().isReplaceable()) {
            return WildGameEvents.SHEAR;
        }
        return before.getMaterial().isReplaceable() || after.getMaterial().isReplaceable() ? null : WildGameEvents.BLOCK_CHANGE;
    }

    private static boolean differs(BlockState before, BlockState after, Property<?> property) {
        return !before.getValue(property).equals(after.getValue(property));
    }

    @Nullable
    private static WildGameEvent openOrClose(BlockState before, BlockState after) {
        if (!differs(before, after, BlockStateProperties.OPEN)) {
            return null;
        }
        return after.getValue(BlockStateProperties.OPEN) ? WildGameEvents.BLOCK_OPEN : WildGameEvents.BLOCK_CLOSE;
    }

    @Nullable
    private static WildGameEvent onOrOff(boolean before, boolean after) {
        return before == after ? null : after ? WildGameEvents.BLOCK_ACTIVATE : WildGameEvents.BLOCK_DEACTIVATE;
    }

    /** An entity that was not there before; the ones that a chunk loads do not come here. */
    public static void onEntityAdded(ServerWorld level, Entity entity) {
        if (entity instanceof ProjectileEntity) {
            Entity owner = ((ProjectileEntity) entity).getOwner();
            Vibrations.post(level, WildGameEvents.PROJECTILE_SHOOT, entity.blockPosition(), owner == null ? entity : owner, null);
        } else if (entity instanceof EyeOfEnderEntity) {
            Vibrations.post(level, WildGameEvents.PROJECTILE_SHOOT, entity.blockPosition(), actor, null);
        } else if (entity instanceof TNTEntity) {
            Vibrations.post(level, WildGameEvents.PRIME_FUSE, entity.blockPosition(), ((TNTEntity) entity).getOwner(), null);
        } else if (entity instanceof LightningBoltEntity) {
            Vibrations.post(level, WildGameEvents.LIGHTNING_STRIKE, entity.blockPosition(), entity, null);
        } else if (actor != null && (entity instanceof ArmorStandEntity || entity instanceof BoatEntity || entity instanceof HangingEntity
                || entity instanceof AbstractMinecartEntity || entity instanceof EnderCrystalEntity || entity instanceof MobEntity)) {
            Vibrations.post(level, WildGameEvents.ENTITY_PLACE, entity.blockPosition(), actor, null);
        }
    }
}

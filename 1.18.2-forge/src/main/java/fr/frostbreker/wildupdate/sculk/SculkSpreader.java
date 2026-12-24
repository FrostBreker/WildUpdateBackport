package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.wildupdate.block.SculkVeinBlock;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.init.ModTags;
import fr.frostbreker.wildupdate.network.WildLevelEventPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Backport of vanilla 1.19 SculkSpreader (level catalyst spreader & worldgen spreader).
 */
public class SculkSpreader {
    public static final int MAX_GROWTH_RATE_RADIUS = 24;
    public static final int MAX_CHARGE = 1000;
    public static final int MAX_CURSORS = 32;
    public static final int SHRIEKER_PLACEMENT_RATE = 11;

    private static final List<Vec3i> NON_CORNER_NEIGHBOURS = buildNonCornerNeighbours();

    private final boolean isWorldGeneration;
    private final TagKey<Block> replaceableBlocks;
    private final int growthSpawnCost;
    private final int noGrowthRadius;
    private final int chargeDecayRate;
    private final int additionalDecayRate;
    private List<ChargeCursor> cursors = new ArrayList<>();

    public SculkSpreader(boolean isWorldGeneration, TagKey<Block> replaceableBlocks,
                         int growthSpawnCost, int noGrowthRadius, int chargeDecayRate, int additionalDecayRate) {
        this.isWorldGeneration = isWorldGeneration;
        this.replaceableBlocks = replaceableBlocks;
        this.growthSpawnCost = growthSpawnCost;
        this.noGrowthRadius = noGrowthRadius;
        this.chargeDecayRate = chargeDecayRate;
        this.additionalDecayRate = additionalDecayRate;
    }

    public static SculkSpreader createLevelSpreader() {
        return new SculkSpreader(false, ModTags.Blocks.SCULK_REPLACEABLE, 10, 4, 10, 5);
    }

    public static SculkSpreader createWorldGenSpreader() {
        return new SculkSpreader(true, ModTags.Blocks.SCULK_REPLACEABLE_WORLD_GEN, 50, 1, 5, 10);
    }

    private static List<Vec3i> buildNonCornerNeighbours() {
        List<Vec3i> list = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int manhattan = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (manhattan == 1 || manhattan == 2) {
                        list.add(new Vec3i(dx, dy, dz));
                    }
                }
            }
        }
        return list;
    }

    public boolean isWorldGeneration() {
        return isWorldGeneration;
    }

    public TagKey<Block> replaceableBlocks() {
        return replaceableBlocks;
    }

    public int growthSpawnCost() {
        return growthSpawnCost;
    }

    public int noGrowthRadius() {
        return noGrowthRadius;
    }

    public int chargeDecayRate() {
        return chargeDecayRate;
    }

    public int additionalDecayRate() {
        return additionalDecayRate;
    }

    public List<ChargeCursor> getCursors() {
        return cursors;
    }

    public void clear() {
        cursors.clear();
    }

    public void addCursors(BlockPos pos, int charge) {
        while (charge > 0) {
            int amount = Math.min(charge, MAX_CHARGE);
            addCursor(new ChargeCursor(pos, amount));
            charge -= amount;
        }
    }

    private void addCursor(ChargeCursor cursor) {
        if (this.cursors.size() < MAX_CURSORS) {
            this.cursors.add(cursor);
        }
    }

    public void save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (ChargeCursor c : cursors) {
            list.add(c.save());
        }
        tag.put("cursors", list);
    }

    public void load(CompoundTag tag) {
        cursors.clear();
        ListTag list = tag.getList("cursors", 10);
        for (int i = 0; i < Math.min(list.size(), MAX_CURSORS); i++) {
            cursors.add(ChargeCursor.load(list.getCompound(i)));
        }
    }

    public void updateCursors(LevelAccessor level, BlockPos originPos, Random random, boolean spreadVeins) {
        if (this.cursors.isEmpty()) {
            return;
        }
        List<ChargeCursor> nextCursors = new ArrayList<>();
        Map<BlockPos, ChargeCursor> byPos = new HashMap<>();
        Map<BlockPos, Integer> totalChargeByPos = new HashMap<>();

        for (ChargeCursor cursor : this.cursors) {
            cursor.update(level, originPos, random, this, spreadVeins);
            if (cursor.charge <= 0) {
                sendSculkLevelEvent(level, cursor.pos, 0);
            } else {
                BlockPos pos = cursor.pos;
                totalChargeByPos.merge(pos, cursor.charge, Integer::sum);
                ChargeCursor existing = byPos.get(pos);
                if (existing == null) {
                    byPos.put(pos, cursor);
                    nextCursors.add(cursor);
                } else if (!this.isWorldGeneration && existing.charge + cursor.charge <= MAX_CHARGE) {
                    existing.mergeWith(cursor);
                } else {
                    nextCursors.add(cursor);
                    if (cursor.charge < existing.charge) {
                        byPos.put(pos, cursor);
                    }
                }
            }
        }

        for (Map.Entry<BlockPos, Integer> entry : totalChargeByPos.entrySet()) {
            BlockPos pos = entry.getKey();
            int charge = entry.getValue();
            ChargeCursor rep = byPos.get(pos);
            Set<Direction> facings = rep != null ? rep.facings : null;
            if (charge > 0 && facings != null) {
                int intensity = (int) (Math.log1p(charge) / 2.3D) + 1;
                int data = (intensity << 6) | packFacings(facings);
                sendSculkLevelEvent(level, pos, data);
            }
        }

        this.cursors = nextCursors;
    }

    private static int packFacings(Set<Direction> facings) {
        int mask = 0;
        for (Direction dir : facings) {
            mask |= (1 << dir.ordinal());
        }
        return mask;
    }

    private static void sendSculkLevelEvent(LevelAccessor level, BlockPos pos, int data) {
        if (level instanceof ServerLevel serverLevel) {
            WildNetwork.CHANNEL.send(
                    PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                            pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 32.0D, serverLevel.dimension())),
                    new WildLevelEventPacket(WildLevelEventPacket.EVENT_SCULK_CHARGE, pos, data)
            );
        }
    }

    public static class ChargeCursor {
        private BlockPos pos;
        private int charge;
        private int updateDelay;
        private int decayDelay;
        @Nullable
        private Set<Direction> facings;

        public ChargeCursor(BlockPos pos, int charge) {
            this(pos, charge, 1, 0, null);
        }

        public ChargeCursor(BlockPos pos, int charge, int decayDelay, int updateDelay, @Nullable Set<Direction> facings) {
            this.pos = pos.immutable();
            this.charge = charge;
            this.decayDelay = decayDelay;
            this.updateDelay = updateDelay;
            this.facings = facings;
        }

        public BlockPos getPos() {
            return pos;
        }

        public int getCharge() {
            return charge;
        }

        public int getDecayDelay() {
            return decayDelay;
        }

        @Nullable
        public Set<Direction> getFacingData() {
            return facings;
        }

        private void mergeWith(ChargeCursor other) {
            this.charge += other.charge;
            other.charge = 0;
            this.updateDelay = Math.min(this.updateDelay, other.updateDelay);
        }

        public void update(LevelAccessor level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins) {
            if (this.charge <= 0 || !shouldUpdate(level, this.pos, spreader.isWorldGeneration)) {
                return;
            }
            if (this.updateDelay > 0) {
                this.updateDelay--;
                return;
            }

            BlockState state = level.getBlockState(this.pos);
            SculkBehaviour behaviour = getBlockBehaviour(state);
            if (spreadVeins && behaviour.attemptSpreadVein(level, this.pos, state, this.facings, spreader.isWorldGeneration)) {
                if (behaviour.canChangeBlockStateOnSpread()) {
                    state = level.getBlockState(this.pos);
                    behaviour = getBlockBehaviour(state);
                }
                level.playSound(null, this.pos, ModSounds.SCULK_SPREAD.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }

            this.charge = behaviour.attemptUseCharge(this, level, originPos, random, spreader, spreadVeins);
            if (this.charge <= 0) {
                behaviour.onDischarged(level, state, this.pos, random);
                return;
            }

            BlockPos nextPos = getValidMovementPos(level, this.pos, random);
            if (nextPos != null) {
                behaviour.onDischarged(level, state, this.pos, random);
                this.pos = nextPos.immutable();
                if (spreader.isWorldGeneration && !this.pos.closerThan(new Vec3i(originPos.getX(), this.pos.getY(), originPos.getZ()), 15.0D)) {
                    this.charge = 0;
                    return;
                }
                state = level.getBlockState(this.pos);
            }

            if (state.getBlock() instanceof SculkBehaviour) {
                this.facings = getAvailableFacings(state);
            }
            this.decayDelay = behaviour.updateDecayDelay(this.decayDelay);
            this.updateDelay = behaviour.getSculkSpreadDelay();
        }

        private static Set<Direction> getAvailableFacings(BlockState state) {
            Set<Direction> set = new HashSet<>();
            for (Direction dir : Direction.values()) {
                if (state.hasProperty(MultifaceBlock.getFaceProperty(dir))
                        && state.getValue(MultifaceBlock.getFaceProperty(dir))) {
                    set.add(dir);
                }
            }
            return set;
        }

        private static boolean shouldUpdate(LevelAccessor level, BlockPos pos, boolean isWorldGen) {
            if (isWorldGen) {
                return true;
            }
            if (level instanceof ServerLevel serverLevel) {
                return serverLevel.shouldTickBlocksAt(net.minecraft.world.level.ChunkPos.asLong(pos));
            }
            return true;
        }

        private static SculkBehaviour getBlockBehaviour(BlockState state) {
            return state.getBlock() instanceof SculkBehaviour b ? b : SculkBehaviour.DEFAULT;
        }

        @Nullable
        private static BlockPos getValidMovementPos(LevelAccessor level, BlockPos pos, Random random) {
            List<Vec3i> offsets = new ArrayList<>(NON_CORNER_NEIGHBOURS);
            Collections.shuffle(offsets, random);
            BlockPos best = null;
            for (Vec3i offset : offsets) {
                BlockPos candidate = pos.offset(offset);
                if (isMovementUnobstructed(level, pos, candidate)) {
                    BlockState candidateState = level.getBlockState(candidate);
                    if (candidateState.getBlock() instanceof SculkBehaviour) {
                        best = candidate;
                        if (SculkVeinBlock.hasSubstrateAccess(level, candidateState, candidate)) {
                            return candidate;
                        }
                    }
                }
            }
            return best;
        }

        private static boolean isMovementUnobstructed(LevelAccessor level, BlockPos from, BlockPos to) {
            if (from.distManhattan(to) == 1) {
                return true;
            }
            BlockPos diff = to.subtract(from);
            Direction xDir = diff.getX() != 0 ? (diff.getX() > 0 ? Direction.EAST : Direction.WEST) : null;
            Direction yDir = diff.getY() != 0 ? (diff.getY() > 0 ? Direction.UP : Direction.DOWN) : null;
            Direction zDir = diff.getZ() != 0 ? (diff.getZ() > 0 ? Direction.SOUTH : Direction.NORTH) : null;

            if (xDir != null && yDir != null) {
                return isUnobstructed(level, from, xDir) || isUnobstructed(level, from, yDir);
            }
            if (xDir != null && zDir != null) {
                return isUnobstructed(level, from, xDir) || isUnobstructed(level, from, zDir);
            }
            if (yDir != null && zDir != null) {
                return isUnobstructed(level, from, yDir) || isUnobstructed(level, from, zDir);
            }
            return true;
        }

        private static boolean isUnobstructed(LevelAccessor level, BlockPos pos, Direction dir) {
            BlockPos neighbor = pos.relative(dir);
            return !level.getBlockState(neighbor).isFaceSturdy(level, neighbor, dir.getOpposite());
        }

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("pos", new int[]{pos.getX(), pos.getY(), pos.getZ()});
            tag.putInt("charge", charge);
            tag.putInt("decay_delay", decayDelay);
            tag.putInt("update_delay", updateDelay);
            if (facings != null) {
                tag.putInt("facings", packFacings(facings));
            }
            return tag;
        }

        public static ChargeCursor load(CompoundTag tag) {
            int[] p = tag.getIntArray("pos");
            BlockPos pos = p.length >= 3 ? new BlockPos(p[0], p[1], p[2]) : BlockPos.ZERO;
            int charge = tag.getInt("charge");
            int decayDelay = tag.getInt("decay_delay");
            int updateDelay = tag.getInt("update_delay");
            Set<Direction> facings = null;
            if (tag.contains("facings")) {
                int mask = tag.getInt("facings");
                facings = new HashSet<>();
                for (Direction d : Direction.values()) {
                    if ((mask & (1 << d.ordinal())) != 0) {
                        facings.add(d);
                    }
                }
            }
            return new ChargeCursor(pos, charge, decayDelay, updateDelay, facings);
        }
    }
}

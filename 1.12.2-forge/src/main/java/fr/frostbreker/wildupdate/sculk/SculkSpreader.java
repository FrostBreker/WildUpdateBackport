package fr.frostbreker.wildupdate.sculk;

import fr.frostbreker.wildupdate.block.BlockSculkVein;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import fr.frostbreker.wildupdate.world.GenWorld;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

public class SculkSpreader {
    public static final int MAX_GROWTH_RATE_RADIUS = 24;
    public static final int MAX_CHARGE = 1000;
    public static final int MAX_CURSORS = 32;
    public static final int SHRIEKER_PLACEMENT_RATE = 11;

    private static final List<Vec3i> NON_CORNER_NEIGHBOURS = buildNonCornerNeighbours();

    private final boolean isWorldGeneration;
    private final Predicate<IBlockState> replaceableBlocks;
    private final int growthSpawnCost;
    private final int noGrowthRadius;
    private final int chargeDecayRate;
    private final int additionalDecayRate;
    private List<ChargeCursor> cursors = new ArrayList<>();

    public SculkSpreader(boolean isWorldGeneration, Predicate<IBlockState> replaceableBlocks,
                         int growthSpawnCost, int noGrowthRadius, int chargeDecayRate, int additionalDecayRate) {
        this.isWorldGeneration = isWorldGeneration;
        this.replaceableBlocks = replaceableBlocks;
        this.growthSpawnCost = growthSpawnCost;
        this.noGrowthRadius = noGrowthRadius;
        this.chargeDecayRate = chargeDecayRate;
        this.additionalDecayRate = additionalDecayRate;
    }

    public static SculkSpreader createLevelSpreader() {
        return new SculkSpreader(false, SculkReplaceable::inWorld, 10, 4, 10, 5);
    }

    public static SculkSpreader createWorldGenSpreader() {
        return new SculkSpreader(true, SculkReplaceable::inWorldGen, 50, 1, 5, 10);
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

    public Predicate<IBlockState> replaceableBlocks() {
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

    public void save(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (ChargeCursor c : cursors) {
            list.appendTag(c.save());
        }
        tag.setTag("cursors", list);
    }

    public void load(NBTTagCompound tag) {
        cursors.clear();
        NBTTagList list = tag.getTagList("cursors", 10);
        for (int i = 0; i < Math.min(list.tagCount(), MAX_CURSORS); i++) {
            cursors.add(ChargeCursor.load(list.getCompoundTagAt(i)));
        }
    }

    public void updateCursors(GenWorld level, BlockPos originPos, Random random, boolean spreadVeins) {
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
            Set<EnumFacing> facings = rep != null ? rep.facings : null;
            if (charge > 0 && facings != null) {
                int intensity = (int) (Math.log1p(charge) / 2.3D) + 1;
                int data = (intensity << 6) | packFacings(facings);
                sendSculkLevelEvent(level, pos, data);
            }
        }

        this.cursors = nextCursors;
    }

    private static int packFacings(Set<EnumFacing> facings) {
        int mask = 0;
        for (EnumFacing dir : facings) {
            mask |= (1 << dir.ordinal());
        }
        return mask;
    }

    private static void sendSculkLevelEvent(GenWorld level, BlockPos pos, int data) {
        if (!level.isGenerating() && level.world() instanceof WorldServer) {
            WildNetwork.sendAround(level.world(), pos, 32.0D, new WildNetwork.PacketLevelEvent(WildNetwork.PacketLevelEvent.EVENT_SCULK_CHARGE, pos, data));
        }
    }

    public static class ChargeCursor {
        private BlockPos pos;
        private int charge;
        private int updateDelay;
        private int decayDelay;
        @Nullable
        private Set<EnumFacing> facings;

        public ChargeCursor(BlockPos pos, int charge) {
            this(pos, charge, 1, 0, null);
        }

        public ChargeCursor(BlockPos pos, int charge, int decayDelay, int updateDelay, @Nullable Set<EnumFacing> facings) {
            this.pos = pos.toImmutable();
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
        public Set<EnumFacing> getFacingData() {
            return facings;
        }

        private void mergeWith(ChargeCursor other) {
            this.charge += other.charge;
            other.charge = 0;
            this.updateDelay = Math.min(this.updateDelay, other.updateDelay);
        }

        public void update(GenWorld level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins) {
            if (this.charge <= 0 || !level.isLoaded(this.pos)) {
                return;
            }
            if (this.updateDelay > 0) {
                this.updateDelay--;
                return;
            }

            IBlockState state = level.getBlockState(this.pos);
            SculkBehaviour behaviour = getBlockBehaviour(state);
            if (spreadVeins && behaviour.attemptSpreadVein(level, this.pos, state, this.facings, spreader.isWorldGeneration)) {
                if (behaviour.canChangeBlockStateOnSpread()) {
                    state = level.getBlockState(this.pos);
                    behaviour = getBlockBehaviour(state);
                }
                level.playSound(this.pos, ModSounds.SCULK_SPREAD, SoundCategory.BLOCKS, 1.0F, 1.0F);
            }

            this.charge = behaviour.attemptUseCharge(this, level, originPos, random, spreader, spreadVeins);
            if (this.charge <= 0) {
                behaviour.onDischarged(level, state, this.pos, random);
                return;
            }

            BlockPos nextPos = getValidMovementPos(level, this.pos, random);
            if (nextPos != null) {
                behaviour.onDischarged(level, state, this.pos, random);
                this.pos = nextPos.toImmutable();
                if (spreader.isWorldGeneration && !GenWorld.closerThan(this.pos, new BlockPos(originPos.getX(), this.pos.getY(), originPos.getZ()), 15.0D)) {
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

        private static Set<EnumFacing> getAvailableFacings(IBlockState state) {
            Set<EnumFacing> set = new HashSet<>();
            for (EnumFacing dir : EnumFacing.values()) {
                if (BlockSculkVein.hasVeinFace(state, dir)) {
                    set.add(dir);
                }
            }
            return set;
        }

        private static SculkBehaviour getBlockBehaviour(IBlockState state) {
            return state.getBlock() instanceof SculkBehaviour ? (SculkBehaviour) state.getBlock() : SculkBehaviour.DEFAULT;
        }

        @Nullable
        private static BlockPos getValidMovementPos(GenWorld level, BlockPos pos, Random random) {
            List<Vec3i> offsets = new ArrayList<>(NON_CORNER_NEIGHBOURS);
            Collections.shuffle(offsets, random);
            BlockPos best = null;
            for (Vec3i offset : offsets) {
                BlockPos candidate = pos.add(offset);
                if (isMovementUnobstructed(level, pos, candidate)) {
                    IBlockState candidateState = level.getBlockState(candidate);
                    if (candidateState.getBlock() instanceof SculkBehaviour) {
                        best = candidate;
                        if (BlockSculkVein.hasSubstrateAccess(level, candidateState, candidate)) {
                            return candidate;
                        }
                    }
                }
            }
            return best;
        }

        private static boolean isMovementUnobstructed(GenWorld level, BlockPos from, BlockPos to) {
            if (from.getX() == to.getX() ? Math.abs(from.getY() - to.getY()) + Math.abs(from.getZ() - to.getZ()) == 1
                    : from.getY() == to.getY() && from.getZ() == to.getZ()) {
                return true;
            }
            BlockPos diff = to.subtract(from);
            EnumFacing xDir = diff.getX() != 0 ? (diff.getX() > 0 ? EnumFacing.EAST : EnumFacing.WEST) : null;
            EnumFacing yDir = diff.getY() != 0 ? (diff.getY() > 0 ? EnumFacing.UP : EnumFacing.DOWN) : null;
            EnumFacing zDir = diff.getZ() != 0 ? (diff.getZ() > 0 ? EnumFacing.SOUTH : EnumFacing.NORTH) : null;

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

        private static boolean isUnobstructed(GenWorld level, BlockPos pos, EnumFacing dir) {
            BlockPos neighbor = pos.offset(dir);
            return !level.isFaceSturdy(neighbor, dir.getOpposite());
        }

        public NBTTagCompound save() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setIntArray("pos", new int[]{pos.getX(), pos.getY(), pos.getZ()});
            tag.setInteger("charge", charge);
            tag.setInteger("decay_delay", decayDelay);
            tag.setInteger("update_delay", updateDelay);
            if (facings != null) {
                tag.setInteger("facings", packFacings(facings));
            }
            return tag;
        }

        public static ChargeCursor load(NBTTagCompound tag) {
            int[] p = tag.getIntArray("pos");
            BlockPos pos = p.length >= 3 ? new BlockPos(p[0], p[1], p[2]) : BlockPos.ORIGIN;
            int charge = tag.getInteger("charge");
            int decayDelay = tag.getInteger("decay_delay");
            int updateDelay = tag.getInteger("update_delay");
            Set<EnumFacing> facings = null;
            if (tag.hasKey("facings")) {
                int mask = tag.getInteger("facings");
                facings = new HashSet<>();
                for (EnumFacing d : EnumFacing.values()) {
                    if ((mask & (1 << d.ordinal())) != 0) {
                        facings.add(d);
                    }
                }
            }
            return new ChargeCursor(pos, charge, decayDelay, updateDelay, facings);
        }
    }
}

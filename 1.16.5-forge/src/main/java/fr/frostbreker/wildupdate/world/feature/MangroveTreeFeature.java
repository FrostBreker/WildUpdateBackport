package fr.frostbreker.wildupdate.world.feature;

import java.util.Arrays;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.util.ResourceLocation;
import com.mojang.serialization.Codec;
import fr.frostbreker.wildupdate.block.MangrovePropaguleBlock;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.VineBlock;
import net.minecraft.fluid.Fluids;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.feature.TreeFeature;
import net.minecraft.world.gen.treedecorator.BeehiveTreeDecorator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

/**
 * The 1.19 mangroves, which 1.16.5's tree feature cannot describe: a trunk standing on stilts, branches that climb
 * away from it, scattered leaves, then vines, hanging propagules and, rarely, a bee nest.
 */
public class MangroveTreeFeature extends Feature<NoFeatureConfig> {
    private static final int UPDATE_FLAGS = 3 | 16;
    private static final int MAX_ROOT_WIDTH = 8;
    private static final int MAX_ROOT_LENGTH = 15;
    private static final float ROOT_SKEW_CHANCE = 0.2F;
    private static final float MOSS_CHANCE = 0.5F;
    private static final float BRANCH_CHANCE = 0.5F;
    private static final int LEAF_ATTEMPTS = 70;
    private static final int LEAF_RADIUS = 3;
    private static final int LEAF_HEIGHT = 2;
    private static final float VINE_CHANCE = 0.125F;
    private static final int VINE_LENGTH = 4;
    private static final float PROPAGULE_CHANCE = 0.14F;
    private static final BeehiveTreeDecorator BEE_NEST = new BeehiveTreeDecorator(0.01F);

    /** From Caves & Cliffs Backport, when it is there. */
    private static final ResourceLocation MOSS_CARPET = new ResourceLocation("cavesandcliffs", "moss_carpet");

    private final boolean tall;

    public MangroveTreeFeature(Codec<NoFeatureConfig> codec, boolean tall) {
        super(codec);
        this.tall = tall;
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        int height = this.tall
                ? 4 + random.nextInt(2) + random.nextInt(10)
                : 2 + random.nextInt(2) + random.nextInt(5);
        BlockPos trunk = origin.above(this.tall ? MathHelper.nextInt(random, 3, 7) : MathHelper.nextInt(random, 1, 3));
        if (origin.getY() < 1 || trunk.getY() + height + 1 > level.getMaxBuildHeight()
                || !hasRoom(level, trunk, height)) {
            return false;
        }

        List<BlockPos> roots = findRoots(level, random, origin, trunk);
        if (roots == null) {
            return false;
        }
        for (BlockPos root : roots) {
            placeRoot(level, random, root);
        }

        Set<BlockPos> logs = new LinkedHashSet<>();
        List<BlockPos> leafCentres = placeTrunk(level, random, trunk, height, logs);
        Set<BlockPos> leaves = new LinkedHashSet<>();
        for (BlockPos centre : leafCentres) {
            placeLeaves(level, random, centre, leaves);
        }
        if (logs.isEmpty() && leaves.isEmpty()) {
            return false;
        }
        updateLeafDistances(level, logs, leaves);

        List<BlockPos> sortedLogs = sortedByHeight(logs);
        List<BlockPos> sortedLeaves = sortedByHeight(leaves);
        for (BlockPos leaf : sortedLeaves) {
            hangVines(level, random, leaf);
        }
        hangPropagules(level, random, sortedLeaves);
        if (!sortedLogs.isEmpty()) {
            BEE_NEST.place(level, random, sortedLogs, sortedLeaves, new HashSet<>(), MutableBoundingBox.getUnknownBox());
        }
        return true;
    }

    /** The trunk must be free over its whole height, and two blocks around its top. */
    private boolean hasRoom(ISeedReader level, BlockPos trunk, int height) {
        int narrowPart = this.tall ? 3 : 2;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int y = 0; y <= height + 1; y++) {
            int radius = y < narrowPart ? 0 : 2;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    pos.setWithOffset(trunk, x, y, z);
                    if (!canPlaceLog(level, pos) && !level.getBlockState(pos).is(BlockTags.LOGS)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** All the root positions, or null when a root has no place or gets too long before touching the ground. */
    private static List<BlockPos> findRoots(ISeedReader level, Random random, BlockPos origin, BlockPos trunk) {
        for (BlockPos pos = origin; pos.getY() < trunk.getY(); pos = pos.above()) {
            if (!canPlaceRoot(level, pos)) {
                return null;
            }
        }
        List<BlockPos> roots = new ArrayList<>();
        roots.add(trunk.below());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos start = trunk.relative(direction);
            List<BlockPos> branch = new ArrayList<>();
            if (!followRoot(level, random, start, direction, trunk, branch, 0)) {
                return null;
            }
            roots.addAll(branch);
            roots.add(start);
        }
        return roots;
    }

    private static boolean followRoot(ISeedReader level, Random random, BlockPos pos, Direction direction, BlockPos trunk, List<BlockPos> branch, int length) {
        if (length == MAX_ROOT_LENGTH || branch.size() > MAX_ROOT_LENGTH) {
            return false;
        }
        for (BlockPos next : nextRoots(random, pos, direction, trunk)) {
            if (canPlaceRoot(level, next)) {
                branch.add(next);
                if (!followRoot(level, random, next, direction, trunk, branch, length + 1)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static List<BlockPos> nextRoots(Random random, BlockPos pos, Direction direction, BlockPos trunk) {
        BlockPos below = pos.below();
        BlockPos beside = pos.relative(direction);
        int distance = pos.distManhattan(trunk);
        if (distance > MAX_ROOT_WIDTH) {
            return Collections.singletonList(below);
        }
        boolean skewed = random.nextFloat() < ROOT_SKEW_CHANCE;
        if (distance > MAX_ROOT_WIDTH - 3) {
            return skewed ? Arrays.asList(below, beside.below()) : Collections.singletonList(below);
        }
        return skewed || !random.nextBoolean() ? Collections.singletonList(below) : Collections.singletonList(beside);
    }

    private static void placeRoot(ISeedReader level, Random random, BlockPos pos) {
        BlockState current = level.getBlockState(pos);
        if (current.is(ModBlocks.MUD.get()) || current.is(ModBlocks.MUDDY_MANGROVE_ROOTS.get())) {
            level.setBlock(pos, ModBlocks.MUDDY_MANGROVE_ROOTS.get().defaultBlockState(), UPDATE_FLAGS);
        } else if (canPlaceRoot(level, pos)) {
            level.setBlock(pos, ModBlocks.MANGROVE_ROOTS.get().defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, current.getFluidState().getType() == Fluids.WATER), UPDATE_FLAGS);
            BlockPos above = pos.above();
            Block moss = ForgeRegistries.BLOCKS.getValue(MOSS_CARPET);
            if (moss != null && moss != Blocks.AIR && random.nextFloat() < MOSS_CHANCE && level.getBlockState(above).isAir()) {
                level.setBlock(above, moss.defaultBlockState(), UPDATE_FLAGS);
            }
        }
    }

    /** Places the trunk and its branches; returns the places leaves grow around. */
    private List<BlockPos> placeTrunk(ISeedReader level, Random random, BlockPos trunk, int height, Set<BlockPos> logs) {
        List<BlockPos> leafCentres = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            BlockPos pos = trunk.above(y);
            if (placeLog(level, pos, logs) && y < height - 1 && random.nextFloat() < BRANCH_CHANCE) {
                Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                int start = Math.max(0, random.nextInt(2) - random.nextInt(2) - 1);
                int steps = MathHelper.nextInt(random, 1, this.tall ? 6 : 4);
                placeBranch(level, pos, direction, start, steps, height, logs, leafCentres);
            }
        }
        leafCentres.add(trunk.above(height));
        return leafCentres;
    }

    private static void placeBranch(ISeedReader level, BlockPos base, Direction direction, int start, int steps, int height,
                                    Set<BlockPos> logs, List<BlockPos> leafCentres) {
        BlockPos end = base.above(start);
        BlockPos pos = base;
        for (int climb = start; climb < height && steps > 0; climb++, steps--) {
            if (climb < 1) {
                continue;
            }
            pos = new BlockPos(pos.getX(), base.getY() + climb, pos.getZ()).relative(direction);
            end = placeLog(level, pos, logs) ? pos.above() : pos;
            leafCentres.add(pos);
        }
        if (end.getY() - base.getY() > 1) {
            leafCentres.add(end);
            leafCentres.add(end.below(2));
        }
    }

    private static boolean placeLog(ISeedReader level, BlockPos pos, Set<BlockPos> logs) {
        if (!canPlaceLog(level, pos)) {
            return false;
        }
        level.setBlock(pos, ModBlocks.MANGROVE_LOG.get().defaultBlockState(), UPDATE_FLAGS);
        logs.add(pos.immutable());
        return true;
    }

    private static void placeLeaves(ISeedReader level, Random random, BlockPos centre, Set<BlockPos> leaves) {
        for (int attempt = 0; attempt < LEAF_ATTEMPTS; attempt++) {
            BlockPos pos = centre.offset(
                    random.nextInt(LEAF_RADIUS) - random.nextInt(LEAF_RADIUS),
                    random.nextInt(LEAF_HEIGHT) - random.nextInt(LEAF_HEIGHT),
                    random.nextInt(LEAF_RADIUS) - random.nextInt(LEAF_RADIUS));
            if (TreeFeature.validTreePos(level, pos)) {
                level.setBlock(pos, ModBlocks.MANGROVE_LEAVES.get().defaultBlockState(), UPDATE_FLAGS);
                leaves.add(pos);
            }
        }
    }

    /** Leaves know how far the nearest log is, and decay beyond 6 blocks. */
    private static void updateLeafDistances(ISeedReader level, Set<BlockPos> logs, Set<BlockPos> leaves) {
        Map<BlockPos, Integer> distances = new HashMap<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos log : logs) {
            distances.put(log, 0);
            queue.add(log);
        }
        while (!queue.isEmpty()) {
            BlockPos pos = queue.remove();
            int distance = distances.get(pos) + 1;
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (distance < 7 && leaves.contains(next) && !distances.containsKey(next)) {
                    distances.put(next, distance);
                    queue.add(next);
                    BlockState state = level.getBlockState(next);
                    if (state.hasProperty(LeavesBlock.DISTANCE)) {
                        level.setBlock(next, state.setValue(LeavesBlock.DISTANCE, distance), UPDATE_FLAGS);
                    }
                }
            }
        }
    }

    private static void hangVines(ISeedReader level, Random random, BlockPos leaf) {
        for (Direction side : new Direction[]{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH}) {
            if (random.nextFloat() >= VINE_CHANCE) {
                continue;
            }
            BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side.getOpposite()), true);
            BlockPos pos = leaf.relative(side);
            for (int length = 0; length <= VINE_LENGTH && level.getBlockState(pos).isAir(); length++) {
                level.setBlock(pos, vine, UPDATE_FLAGS);
                pos = pos.below();
            }
        }
    }

    private static void hangPropagules(ISeedReader level, Random random, List<BlockPos> leaves) {
        List<BlockPos> shuffled = new ArrayList<>(leaves);
        Collections.shuffle(shuffled, random);
        Set<BlockPos> tooClose = new HashSet<>();
        for (BlockPos leaf : shuffled) {
            BlockPos pos = leaf.below();
            if (!tooClose.contains(pos) && random.nextFloat() < PROPAGULE_CHANCE
                    && level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isAir()) {
                for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                    tooClose.add(near.immutable());
                }
                level.setBlock(pos, MangrovePropaguleBlock.createNewHangingPropagule(random.nextInt(5)), UPDATE_FLAGS);
            }
        }
    }

    private static List<BlockPos> sortedByHeight(Set<BlockPos> positions) {
        List<BlockPos> sorted = new ArrayList<>(positions);
        sorted.sort(Comparator.comparingInt(BlockPos::getY));
        return sorted;
    }

    private static boolean canPlaceRoot(ISeedReader level, BlockPos pos) {
        return TreeFeature.validTreePos(level, pos) || level.getBlockState(pos).is(ModTags.Blocks.MANGROVE_ROOTS_CAN_GROW_THROUGH);
    }

    private static boolean canPlaceLog(ISeedReader level, BlockPos pos) {
        return TreeFeature.validTreePos(level, pos) || level.getBlockState(pos).is(ModTags.Blocks.MANGROVE_LOGS_CAN_GROW_THROUGH);
    }
}

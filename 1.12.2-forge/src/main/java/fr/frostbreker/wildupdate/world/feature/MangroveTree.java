package fr.frostbreker.wildupdate.world.feature;

import fr.frostbreker.wildupdate.block.BlockMangrovePropagule;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.world.GenWorld;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockVine;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The 1.19 mangroves: a trunk standing on stilts, branches that climb away from it, scattered leaves, vines and propagules. */
public final class MangroveTree {
    private static final int MAX_WATER_DEPTH = 5;
    private static final float TALL_CHANCE = 0.85F;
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
    /** From Caves and Cliffs Backport. */
    private static final ResourceLocation MOSS_CARPET = new ResourceLocation("cavesandcliffs", "moss_carpet");

    private final GenWorld level;
    private final Random random;
    private final boolean tall;

    private MangroveTree(GenWorld level, Random random, boolean tall) {
        this.level = level;
        this.random = random;
        this.tall = tall;
    }

    /** One try of a mangrove swamp: where a propagule could live and under at most 5 blocks of water. */
    public static boolean tryGrow(GenWorld level, Random random, BlockPos origin) {
        int depth = 0;
        while (depth <= MAX_WATER_DEPTH && level.getBlockState(origin.up(depth)).getMaterial() == Material.WATER) {
            depth++;
        }
        return depth <= MAX_WATER_DEPTH && BlockMangrovePropagule.canLiveOn(level.getBlockState(origin.down())) && grow(level, random, origin);
    }

    public static boolean grow(GenWorld level, Random random, BlockPos origin) {
        return new MangroveTree(level, random, random.nextFloat() < TALL_CHANCE).place(origin);
    }

    private boolean place(BlockPos origin) {
        int height = this.tall
                ? 4 + this.random.nextInt(2) + this.random.nextInt(10)
                : 2 + this.random.nextInt(2) + this.random.nextInt(5);
        BlockPos trunk = origin.up(this.tall ? MathHelper.getInt(this.random, 3, 7) : MathHelper.getInt(this.random, 1, 3));
        if (origin.getY() < 1 || trunk.getY() + height + 1 > 255 || !this.hasRoom(trunk, height)) {
            return false;
        }
        List<BlockPos> roots = this.findRoots(origin, trunk);
        if (roots == null) {
            return false;
        }
        roots.forEach(this::placeRoot);
        Set<BlockPos> logs = new LinkedHashSet<>();
        Set<BlockPos> leaves = new LinkedHashSet<>();
        for (BlockPos centre : this.placeTrunk(trunk, height, logs)) {
            this.placeLeaves(centre, leaves);
        }
        if (logs.isEmpty() && leaves.isEmpty()) {
            return false;
        }
        List<BlockPos> sorted = new ArrayList<>(leaves);
        sorted.sort((a, b) -> Integer.compare(a.getY(), b.getY()));
        sorted.forEach(this::hangVines);
        this.hangPropagules(sorted);
        return true;
    }

    /** The trunk must be free over its whole height, and two blocks around its top. */
    private boolean hasRoom(BlockPos trunk, int height) {
        int narrowPart = this.tall ? 3 : 2;
        for (int y = 0; y <= height + 1; y++) {
            int radius = y < narrowPart ? 0 : 2;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = trunk.add(x, y, z);
                    if (!this.canPlaceLog(pos) && !this.level.getBlockState(pos).getBlock().isWood(this.level.world(), pos)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** All the root positions, or null when a root has no place or gets too long before touching the ground. */
    private List<BlockPos> findRoots(BlockPos origin, BlockPos trunk) {
        for (BlockPos pos = origin; pos.getY() < trunk.getY(); pos = pos.up()) {
            if (!this.canPlaceRoot(pos)) {
                return null;
            }
        }
        List<BlockPos> roots = new ArrayList<>();
        roots.add(trunk.down());
        for (EnumFacing direction : EnumFacing.HORIZONTALS) {
            BlockPos start = trunk.offset(direction);
            List<BlockPos> branch = new ArrayList<>();
            if (!this.followRoot(start, direction, trunk, branch, 0)) {
                return null;
            }
            roots.addAll(branch);
            roots.add(start);
        }
        return roots;
    }

    private boolean followRoot(BlockPos pos, EnumFacing direction, BlockPos trunk, List<BlockPos> branch, int length) {
        if (length == MAX_ROOT_LENGTH || branch.size() > MAX_ROOT_LENGTH) {
            return false;
        }
        for (BlockPos next : this.nextRoots(pos, direction, trunk)) {
            if (this.canPlaceRoot(next)) {
                branch.add(next);
                if (!this.followRoot(next, direction, trunk, branch, length + 1)) {
                    return false;
                }
            }
        }
        return true;
    }

    private List<BlockPos> nextRoots(BlockPos pos, EnumFacing direction, BlockPos trunk) {
        BlockPos below = pos.down();
        BlockPos beside = pos.offset(direction);
        int distance = Math.abs(pos.getX() - trunk.getX()) + Math.abs(pos.getY() - trunk.getY()) + Math.abs(pos.getZ() - trunk.getZ());
        if (distance > MAX_ROOT_WIDTH) {
            return Collections.singletonList(below);
        }
        boolean skewed = this.random.nextFloat() < ROOT_SKEW_CHANCE;
        if (distance > MAX_ROOT_WIDTH - 3) {
            return skewed ? Arrays.asList(below, beside.down()) : Collections.singletonList(below);
        }
        return Collections.singletonList(skewed || !this.random.nextBoolean() ? below : beside);
    }

    private void placeRoot(BlockPos pos) {
        Block current = this.level.getBlockState(pos).getBlock();
        if (current == ModBlocks.MUD || current == ModBlocks.MUDDY_MANGROVE_ROOTS) {
            this.level.setBlockState(pos, ModBlocks.MUDDY_MANGROVE_ROOTS.getDefaultState(), 3);
        } else if (this.canPlaceRoot(pos)) {
            this.level.setBlockState(pos, ModBlocks.MANGROVE_ROOTS.getDefaultState(), 3);
            Block moss = Block.REGISTRY.getObject(MOSS_CARPET);
            if (moss != Blocks.AIR && this.random.nextFloat() < MOSS_CHANCE && this.level.isAir(pos.up())) {
                this.level.setBlockState(pos.up(), moss.getDefaultState(), 3);
            }
        }
    }

    /** Places the trunk and its branches; returns the places leaves grow around. */
    private List<BlockPos> placeTrunk(BlockPos trunk, int height, Set<BlockPos> logs) {
        List<BlockPos> leafCentres = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            BlockPos pos = trunk.up(y);
            if (this.placeLog(pos, logs) && y < height - 1 && this.random.nextFloat() < BRANCH_CHANCE) {
                EnumFacing direction = EnumFacing.byHorizontalIndex(this.random.nextInt(4));
                int start = Math.max(0, this.random.nextInt(2) - this.random.nextInt(2) - 1);
                this.placeBranch(pos, direction, start, MathHelper.getInt(this.random, 1, this.tall ? 6 : 4), height, logs, leafCentres);
            }
        }
        leafCentres.add(trunk.up(height));
        return leafCentres;
    }

    private void placeBranch(BlockPos base, EnumFacing direction, int start, int steps, int height, Set<BlockPos> logs, List<BlockPos> leafCentres) {
        BlockPos end = base.up(start);
        BlockPos pos = base;
        for (int climb = start; climb < height && steps > 0; climb++, steps--) {
            if (climb < 1) {
                continue;
            }
            pos = new BlockPos(pos.getX(), base.getY() + climb, pos.getZ()).offset(direction);
            end = this.placeLog(pos, logs) ? pos.up() : pos;
            leafCentres.add(pos);
        }
        if (end.getY() - base.getY() > 1) {
            leafCentres.add(end);
            leafCentres.add(end.down(2));
        }
    }

    private boolean placeLog(BlockPos pos, Set<BlockPos> logs) {
        if (!this.canPlaceLog(pos) || !this.level.setBlockState(pos, ModBlocks.MANGROVE_LOG.getDefaultState(), 3)) {
            return false;
        }
        logs.add(pos);
        return true;
    }

    private void placeLeaves(BlockPos centre, Set<BlockPos> leaves) {
        IBlockState state = ModBlocks.MANGROVE_LEAVES.getDefaultState().withProperty(BlockLeaves.CHECK_DECAY, false);
        for (int attempt = 0; attempt < LEAF_ATTEMPTS; attempt++) {
            BlockPos pos = centre.add(
                    this.random.nextInt(LEAF_RADIUS) - this.random.nextInt(LEAF_RADIUS),
                    this.random.nextInt(LEAF_HEIGHT) - this.random.nextInt(LEAF_HEIGHT),
                    this.random.nextInt(LEAF_RADIUS) - this.random.nextInt(LEAF_RADIUS));
            if (!leaves.contains(pos) && this.isFree(pos) && this.level.setBlockState(pos, state, 3)) {
                leaves.add(pos);
            }
        }
    }

    private void hangVines(BlockPos leaf) {
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            if (this.random.nextFloat() >= VINE_CHANCE) {
                continue;
            }
            IBlockState vine = Blocks.VINE.getDefaultState().withProperty(BlockVine.getPropertyFor(side.getOpposite()), true);
            BlockPos pos = leaf.offset(side);
            for (int length = 0; length <= VINE_LENGTH && this.level.isAir(pos); length++) {
                this.level.setBlockState(pos, vine, 3);
                pos = pos.down();
            }
        }
    }

    private void hangPropagules(List<BlockPos> leaves) {
        List<BlockPos> shuffled = new ArrayList<>(leaves);
        Collections.shuffle(shuffled, this.random);
        Set<BlockPos> tooClose = new HashSet<>();
        for (BlockPos leaf : shuffled) {
            BlockPos pos = leaf.down();
            if (!tooClose.contains(pos) && this.random.nextFloat() < PROPAGULE_CHANCE && this.level.isAir(pos) && this.level.isAir(pos.down())) {
                BlockPos.getAllInBox(pos.add(-1, 0, -1), pos.add(1, 0, 1)).forEach(tooClose::add);
                this.level.setBlockState(pos, BlockMangrovePropagule.hanging(this.random.nextInt(5)), 3);
            }
        }
    }

    /** Where any tree can grow. */
    private boolean isFree(BlockPos pos) {
        IBlockState state = this.level.getBlockState(pos);
        return GenWorld.isAir(state) || state.getMaterial() == Material.LEAVES || state.getMaterial() == Material.VINE
                || state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER;
    }

    private boolean canPlaceLog(BlockPos pos) {
        Block block = this.level.getBlockState(pos).getBlock();
        return this.isFree(pos) || block == ModBlocks.MUD || block == ModBlocks.MUDDY_MANGROVE_ROOTS || block == ModBlocks.MANGROVE_ROOTS
                || block == ModBlocks.MANGROVE_LOG || block == ModBlocks.MANGROVE_PROPAGULE || MOSS_CARPET.equals(block.getRegistryName());
    }

    private boolean canPlaceRoot(BlockPos pos) {
        return this.canPlaceLog(pos) || this.level.getBlockState(pos).getBlock() == Blocks.SNOW_LAYER;
    }
}

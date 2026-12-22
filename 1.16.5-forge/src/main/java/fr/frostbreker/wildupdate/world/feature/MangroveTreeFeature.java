package fr.frostbreker.wildupdate.world.feature;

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
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class MangroveTreeFeature extends Feature<NoFeatureConfig> {
    private static final ResourceLocation MOSS_CARPET_ID = new ResourceLocation("cavesandcliffs", "moss_carpet");
    private final boolean tall;

    public MangroveTreeFeature(Codec<NoFeatureConfig> codec, boolean tall) {
        super(codec);
        this.tall = tall;
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        // 1.19 placement: on solid ground (never on leaves or another tree) under at most 2 blocks of water.
        BlockPos ground = origin.below();
        BlockState groundState = level.getBlockState(ground);
        if (groundState.is(net.minecraft.tags.BlockTags.LEAVES) || groundState.is(net.minecraft.tags.BlockTags.LOGS)
                || !groundState.isFaceSturdy(level, ground, Direction.UP)) {
            return false;
        }
        int water = 0;
        while (water <= 2 && level.getFluidState(origin.above(water)).is(net.minecraft.tags.FluidTags.WATER)) {
            water++;
        }
        if (water > 2) {
            return false;
        }
        int trunkOffsetY = tall ? (3 + random.nextInt(5)) : (1 + random.nextInt(3));
        BlockPos trunkOrigin = origin.above(trunkOffsetY);

        for (int y = 0; y <= trunkOffsetY; y++) {
            BlockPos check = origin.above(y);
            if (!canRootGrowThrough(level.getBlockState(check))) {
                return false;
            }
        }

        int baseHeight = tall ? 4 : 2;
        int heightRandA = 1;
        int heightRandB = tall ? 9 : 4;
        int trunkHeight = baseHeight + random.nextInt(heightRandA + 1) + random.nextInt(heightRandB + 1);

        List<BlockPos> rootPositions = new ArrayList<>();
        rootPositions.add(trunkOrigin.below());
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos start = trunkOrigin.relative(dir);
            if (!simulateRoots(level, random, start, dir, trunkOrigin, rootPositions, 0)) {
                return false;
            }
        }

        for (BlockPos rootPos : rootPositions) {
            placeRootBlock(level, random, rootPos);
        }

        List<BlockPos> foliageCenters = new ArrayList<>();
        for (int i = 0; i < trunkHeight; i++) {
            BlockPos logPos = trunkOrigin.above(i);
            placeLog(level, logPos);
            if (i < trunkHeight - 1 && random.nextFloat() < 0.5F) {
                Direction branchDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                int branchSteps = 1 + random.nextInt(tall ? 6 : 4);
                int branchLen = random.nextInt(2);
                BlockPos.Mutable cursor = logPos.mutable();
                int climbed = 0;
                for (int s = 0; s < branchSteps; s++) {
                    cursor.move(branchDir);
                    if (s >= branchLen) {
                        cursor.move(Direction.UP);
                        climbed++;
                    }
                    if (!canLogGrowThrough(level.getBlockState(cursor))) {
                        break;
                    }
                    placeLog(level, cursor.immutable());
                    foliageCenters.add(cursor.immutable());
                }
                if (climbed > 1) {
                    foliageCenters.add(cursor.immutable());
                    foliageCenters.add(cursor.below(2).immutable());
                }
            }
        }
        foliageCenters.add(trunkOrigin.above(trunkHeight));

        Set<BlockPos> placedLeaves = new HashSet<>();
        for (BlockPos center : foliageCenters) {
            for (int attempt = 0; attempt < 70; attempt++) {
                int dx = random.nextInt(4) - random.nextInt(4);
                int dy = random.nextInt(3) - random.nextInt(3);
                int dz = random.nextInt(4) - random.nextInt(4);
                BlockPos leafPos = center.offset(dx, dy, dz);
                BlockState existing = level.getBlockState(leafPos);
                if (existing.isAir() || existing.getMaterial().isReplaceable()) {
                    BlockState leaf = ModBlocks.MANGROVE_LEAVES.get().defaultBlockState()
                            .setValue(LeavesBlock.DISTANCE, 1)
                            .setValue(LeavesBlock.PERSISTENT, false);
                    level.setBlock(leafPos, leaf, 2);
                    placedLeaves.add(leafPos.immutable());
                }
            }
        }

        List<BlockPos> shuffledLeaves = new ArrayList<>(placedLeaves);
        Collections.shuffle(shuffledLeaves, random);
        Set<BlockPos> excluded = new HashSet<>();
        for (BlockPos leafPos : shuffledLeaves) {
            BlockPos below = leafPos.below();
            if (!excluded.contains(below)
                    && random.nextFloat() < 0.14F
                    && level.getBlockState(below).isAir()
                    && level.getBlockState(below.below()).isAir()) {
                int age = random.nextInt(5);
                level.setBlock(below, MangrovePropaguleBlock.createNewHangingPropagule(age), 2);
                for (int ex = -1; ex <= 1; ex++) {
                    for (int ez = -1; ez <= 1; ez++) {
                        excluded.add(below.offset(ex, 0, ez));
                    }
                }
            }
            if (random.nextFloat() < 0.125F) {
                Direction vineDir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                BlockPos vinePos = leafPos.relative(vineDir);
                if (level.getBlockState(vinePos).isAir()) {
                    BlockState vineState = Blocks.VINE.defaultBlockState()
                            .setValue(VineBlock.getPropertyForFace(vineDir.getOpposite()), true);
                    for (int v = 0; v < 4 && level.getBlockState(vinePos.below(v)).isAir(); v++) {
                        level.setBlock(vinePos.below(v), vineState, 2);
                    }
                }
            }
        }

        return true;
    }

    private boolean simulateRoots(ISeedReader level, Random random, BlockPos pos, Direction dir,
                                  BlockPos trunkOrigin, List<BlockPos> out, int length) {
        if (length >= 15 || out.size() > 64) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (!canRootGrowThrough(state)) {
            return true;
        }
        out.add(pos.immutable());

        BlockPos below = pos.below();
        if (!canRootGrowThrough(level.getBlockState(below))) {
            return true;
        }

        int horizDist = Math.abs(pos.getX() - trunkOrigin.getX()) + Math.abs(pos.getZ() - trunkOrigin.getZ());
        if (horizDist > 8) {
            return simulateRoots(level, random, below, dir, trunkOrigin, out, length + 1);
        } else if (horizDist > 5) {
            if (random.nextFloat() < 0.2F) {
                return simulateRoots(level, random, below.relative(dir), dir, trunkOrigin, out, length + 1);
            }
            return simulateRoots(level, random, below, dir, trunkOrigin, out, length + 1);
        } else {
            if (random.nextFloat() < 0.2F) {
                return simulateRoots(level, random, below, dir, trunkOrigin, out, length + 1);
            }
            BlockPos next = random.nextBoolean() ? pos.relative(dir) : below;
            return simulateRoots(level, random, next, dir, trunkOrigin, out, length + 1);
        }
    }

    private static void placeRootBlock(ISeedReader level, Random random, BlockPos pos) {
        BlockState existing = level.getBlockState(pos);
        if (existing.is(ModBlocks.MUD.get()) || existing.is(ModBlocks.MUDDY_MANGROVE_ROOTS.get())) {
            level.setBlock(pos, ModBlocks.MUDDY_MANGROVE_ROOTS.get().defaultBlockState(), 2);
        } else {
            boolean water = existing.getFluidState().getType() == Fluids.WATER;
            level.setBlock(pos, ModBlocks.MANGROVE_ROOTS.get().defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, water), 2);
            if (!water && random.nextFloat() < 0.5F && level.getBlockState(pos.above()).isAir()) {
                Block mossCarpet = ForgeRegistries.BLOCKS.getValue(MOSS_CARPET_ID);
                if (mossCarpet != null && mossCarpet != Blocks.AIR) {
                    level.setBlock(pos.above(), mossCarpet.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void placeLog(ISeedReader level, BlockPos pos) {
        if (canLogGrowThrough(level.getBlockState(pos))) {
            level.setBlock(pos, ModBlocks.MANGROVE_LOG.get().defaultBlockState(), 2);
        }
    }

    private static boolean canRootGrowThrough(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER) || state.is(ModTags.Blocks.MANGROVE_ROOTS_CAN_GROW_THROUGH);
    }

    private static boolean canLogGrowThrough(BlockState state) {
        return state.isAir() || state.is(Blocks.WATER) || state.is(ModTags.Blocks.MANGROVE_LOGS_CAN_GROW_THROUGH);
    }
}

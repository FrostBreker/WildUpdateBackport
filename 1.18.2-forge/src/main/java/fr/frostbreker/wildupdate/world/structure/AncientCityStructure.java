package fr.frostbreker.wildupdate.world.structure;

import com.mojang.serialization.Codec;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.StructureFeature;
import net.minecraft.world.level.levelgen.feature.configurations.JigsawConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PieceGenerator;
import net.minecraft.world.level.levelgen.structure.pieces.PieceGeneratorSupplier;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Optional;
import java.util.Random;

/**
 * The 1.19 Ancient City: its centre is held by the "city_anchor" jigsaw at height -27, its pieces may lie up to
 * 116 blocks away, and the terrain is hollowed out around them (see BeardifierMixin).
 */
public class AncientCityStructure extends StructureFeature<JigsawConfiguration> {
    public static final int MAX_DISTANCE_FROM_CENTER = 116;
    /** How far the terrain is reshaped around the pieces. */
    public static final int TERRAIN_MARGIN = 12;
    private static final int ANCHOR_Y = -27;
    private static final String ANCHOR_NAME = "minecraft:city_anchor";

    /** Set while the pieces of a city are being chosen, for JigsawPlacementMixin. */
    private static final ThreadLocal<Boolean> ASSEMBLING = ThreadLocal.withInitial(() -> false);

    public AncientCityStructure(Codec<JigsawConfiguration> codec) {
        super(codec, AncientCityStructure::createPiecesGenerator);
    }

    public static boolean isAssembling() {
        return ASSEMBLING.get();
    }

    @Override
    public GenerationStep.Decoration step() {
        return GenerationStep.Decoration.UNDERGROUND_DECORATION;
    }

    private static Optional<PieceGenerator<JigsawConfiguration>> createPiecesGenerator(PieceGeneratorSupplier.Context<JigsawConfiguration> context) {
        if (!BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ANCIENT_CITY)) {
            return Optional.empty();
        }
        BlockPos anchor = new BlockPos(context.chunkPos().getMinBlockX(), ANCHOR_Y, context.chunkPos().getMinBlockZ());

        // Same draws as JigsawPlacement makes, to know where the anchor of the chosen centre will be
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureSeed(context.seed(), context.chunkPos().x, context.chunkPos().z);
        Rotation rotation = Rotation.getRandom(random);
        StructurePoolElement centre = context.config().startPool().value().getRandomTemplate(random);
        BlockPos start = null;
        for (StructureTemplate.StructureBlockInfo jigsaw : centre.getShuffledJigsawBlocks(context.structureManager(), anchor, rotation, new Random(0L))) {
            if (jigsaw.nbt != null && ANCHOR_NAME.equals(jigsaw.nbt.getString("name"))) {
                Vec3i offset = jigsaw.pos.subtract(anchor);
                start = anchor.subtract(offset);
                break;
            }
        }
        if (start == null) {
            return Optional.empty();
        }
        BoundingBox box = centre.getBoundingBox(context.structureManager(), start, rotation);
        boolean validBiome = context.validBiome().test(context.chunkGenerator().getNoiseBiome(
                QuartPos.fromBlock((box.maxX() + box.minX()) / 2),
                QuartPos.fromBlock(ANCHOR_Y),
                QuartPos.fromBlock((box.maxZ() + box.minZ()) / 2)));
        if (!validBiome) {
            return Optional.empty();
        }

        // The biome was tested at the height of the anchor, as 1.19 does, and not under the city
        PieceGeneratorSupplier.Context<JigsawConfiguration> anyBiome = new PieceGeneratorSupplier.Context<>(
                context.chunkGenerator(), context.biomeSource(), context.seed(), context.chunkPos(), context.config(),
                context.heightAccessor(), biome -> true, context.structureManager(), context.registryAccess());
        return JigsawPlacement.addPieces(anyBiome, PoolElementStructurePiece::new, start, false, false)
                .map(generator -> (pieces, generatorContext) -> {
                    ASSEMBLING.set(true);
                    try {
                        generator.generatePieces(pieces, generatorContext);
                    } finally {
                        ASSEMBLING.set(false);
                    }
                });
    }
}

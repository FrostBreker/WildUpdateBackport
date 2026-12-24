package fr.frostbreker.wildupdate.world.structure;

import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/** Puts the parts of a building together: each part is attached where two jigsaws face each other. */
public final class JigsawBuilder {
    private static final int REACH = 116;

    /** The space where parts can go: a limit minus the parts that are already there. */
    private static final class FreeSpace {
        private final StructureBoundingBox limit;
        private final List<StructureBoundingBox> taken = new ArrayList<>();

        private FreeSpace(StructureBoundingBox limit) {
            this.limit = limit;
        }

        private boolean fits(StructureBoundingBox box) {
            if (box.minX < this.limit.minX || box.minY < this.limit.minY || box.minZ < this.limit.minZ
                    || box.maxX > this.limit.maxX || box.maxY > this.limit.maxY || box.maxZ > this.limit.maxZ) {
                return false;
            }
            for (StructureBoundingBox other : this.taken) {
                if (other.intersectsWith(box)) {
                    return false;
                }
            }
            return true;
        }
    }

    private static final class Open {
        private final PlacedPiece piece;
        private final FreeSpace around;
        private final int depth;

        private Open(PlacedPiece piece, FreeSpace around, int depth) {
            this.piece = piece;
            this.around = around;
            this.depth = depth;
        }
    }

    private final JigsawPools pools;
    private final Random random;
    private final int maxDepth;
    private final int ground;
    private final List<PlacedPiece> pieces = new ArrayList<>();
    private final Deque<Open> open = new ArrayDeque<>();

    private JigsawBuilder(JigsawPools pools, Random random, int maxDepth, int ground) {
        this.pools = pools;
        this.random = random;
        this.maxDepth = maxDepth;
        this.ground = ground;
    }

    /** @param floor the height of the block under the entrance of the first part */
    public static List<PlacedPiece> build(JigsawPools pools, String startPool, int x, int floor, int z, int maxDepth, Random random) {
        JigsawBuilder builder = new JigsawBuilder(pools, random, maxDepth, floor + 1);
        Rotation rotation = Rotation.values()[random.nextInt(4)];
        List<JigsawPools.Element> starts = pools.shuffled(startPool, random);
        if (starts.isEmpty() || starts.get(0).template == null) {
            return builder.pieces;
        }
        JigsawPools.Element start = starts.get(0);
        PlacedPiece piece = new PlacedPiece(start.template, new BlockPos(x, floor, z), rotation, start.processor);
        builder.pieces.add(piece);
        int centerX = (piece.box.minX + piece.box.maxX) / 2;
        int centerZ = (piece.box.minZ + piece.box.maxZ) / 2;
        FreeSpace world = new FreeSpace(new StructureBoundingBox(centerX - REACH, floor + 1 - REACH, centerZ - REACH, centerX + REACH, floor + 1 + REACH, centerZ + REACH));
        world.taken.add(piece.box);
        builder.open.add(new Open(piece, world, 0));
        while (!builder.open.isEmpty()) {
            builder.extend(builder.open.remove());
        }
        return builder.pieces;
    }

    private List<StructureTemplate.Jigsaw> jigsaws(StructureTemplate template, Rotation rotation) {
        List<StructureTemplate.Jigsaw> jigsaws = new ArrayList<>();
        template.jigsaws.forEach(jigsaw -> jigsaws.add(jigsaw.rotate(rotation)));
        Collections.shuffle(jigsaws, this.random);
        return jigsaws;
    }

    private void extend(Open from) {
        FreeSpace within = null;
        for (StructureTemplate.Jigsaw jigsaw : this.jigsaws(from.piece.template, from.piece.rotation)) {
            BlockPos exit = from.piece.origin.add(jigsaw.pos).offset(jigsaw.front);
            FreeSpace space = from.around;
            if (from.piece.box.isVecInside(exit)) {
                if (within == null) {
                    within = new FreeSpace(from.piece.box);
                }
                space = within;
            }
            if (from.depth < this.maxDepth) {
                this.attach(from.piece, jigsaw, exit, space, from.depth + 1);
            }
        }
    }

    private void attach(PlacedPiece from, StructureTemplate.Jigsaw jigsaw, BlockPos exit, FreeSpace space, int depth) {
        for (JigsawPools.Element element : this.pools.shuffled(jigsaw.pool, this.random)) {
            if (element.template == null) {
                return;
            }
            List<Rotation> rotations = Arrays.asList(Rotation.values().clone());
            Collections.shuffle(rotations, this.random);
            for (Rotation rotation : rotations) {
                for (StructureTemplate.Jigsaw other : this.jigsaws(element.template, rotation)) {
                    if (!jigsaw.fits(other)) {
                        continue;
                    }
                    PlacedPiece piece = new PlacedPiece(element.template, exit.subtract(other.pos), rotation, element.processor);
                    if (space.fits(piece.box)) {
                        space.taken.add(piece.box);
                        from.junctions.add(new BlockPos(exit.getX(), this.ground, exit.getZ()));
                        piece.junctions.add(new BlockPos(exit.getX() - jigsaw.front.getXOffset(), this.ground - jigsaw.front.getYOffset(), exit.getZ() - jigsaw.front.getZOffset()));
                        this.pieces.add(piece);
                        this.open.add(new Open(piece, space, depth));
                        return;
                    }
                }
            }
        }
    }
}

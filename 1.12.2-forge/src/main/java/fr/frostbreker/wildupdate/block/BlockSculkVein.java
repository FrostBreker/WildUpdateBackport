package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkReplaceable;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import fr.frostbreker.wildupdate.world.GenWorld;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Sculk veins on any of the six faces. There are 64 combinations and a 1.12 block only has 16 values: the values hold
 * the four sides, and four blocks hold the ceiling and the floor.
 */
public class BlockSculkVein extends ShapedBlock implements SculkBehaviour {
    public static final PropertyBool[] FACES = new PropertyBool[6];
    private static final AxisAlignedBB[] BOXES = {
            box(0, 0, 0, 16, 1, 16), box(0, 15, 0, 16, 16, 16), box(0, 0, 0, 16, 16, 1),
            box(0, 0, 15, 16, 16, 16), box(0, 0, 0, 1, 16, 16), box(15, 0, 0, 16, 16, 16)};

    static {
        for (EnumFacing face : EnumFacing.values()) {
            FACES[face.getIndex()] = PropertyBool.create(face.getName());
        }
    }

    private final boolean down;
    private final boolean up;

    public BlockSculkVein(boolean down, boolean up) {
        super(WATER_PLANT, MapColor.BLACK, 0.2F, ModSounds.SOUND_TYPE_SCULK_VEIN);
        this.down = down;
        this.up = up;
        this.setHarvestLevel("hoe", 0);
        this.setDefaultState(this.getStateFromMeta(0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACES);
    }

    /** A vein without any face comes from the first versions of the mod: it lies on the floor. */
    @Override
    public IBlockState getStateFromMeta(int meta) {
        IBlockState state = this.blockState.getBaseState().withProperty(FACES[0], this.down || !this.up && meta == 0).withProperty(FACES[1], this.up);
        for (int i = 0; i < 4; i++) {
            state = state.withProperty(FACES[i + 2], (meta & 1 << i) != 0);
        }
        return state;
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int meta = 0;
        for (int i = 0; i < 4; i++) {
            meta |= state.getValue(FACES[i + 2]) ? 1 << i : 0;
        }
        return meta;
    }

    public static boolean hasVeinFace(IBlockState state, EnumFacing face) {
        return state.getBlock() instanceof BlockSculkVein && state.getValue(FACES[face.getIndex()]);
    }

    /** The faces as bits, in the order of {@link EnumFacing}. */
    public static int faces(IBlockState state) {
        int faces = 0;
        for (EnumFacing face : EnumFacing.values()) {
            faces |= hasVeinFace(state, face) ? 1 << face.getIndex() : 0;
        }
        return faces;
    }

    @SuppressWarnings("deprecation")
    public static IBlockState of(int faces) {
        return ModBlocks.SCULK_VEINS[faces & 3].getStateFromMeta(faces >> 2);
    }

    /** Whether the block at this place can hold a vein that grows in the given direction. */
    public static boolean canAttachVeinTo(GenWorld level, BlockPos support, EnumFacing direction) {
        Block block = level.getBlockState(support).getBlock();
        return !(block instanceof BlockSculkVein) && block != ModBlocks.SCULK_CATALYST && level.isFaceSturdy(support, direction.getOpposite());
    }

    public static boolean hasSubstrateAccess(GenWorld level, IBlockState state, BlockPos pos) {
        for (EnumFacing face : EnumFacing.values()) {
            if (hasVeinFace(state, face) && SculkReplaceable.inWorld(level.getBlockState(pos.offset(face)))) {
                return true;
            }
        }
        return false;
    }

    /** Puts veins on the given faces, where something holds them. */
    public static boolean regrow(GenWorld level, BlockPos pos, IBlockState current, Collection<EnumFacing> faces) {
        int placed = 0;
        for (EnumFacing face : faces) {
            placed |= canAttachVeinTo(level, pos.offset(face), face) ? 1 << face.getIndex() : 0;
        }
        return placed != 0 && level.setBlockState(pos, of(placed), 3);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        AxisAlignedBB result = null;
        for (EnumFacing face : EnumFacing.values()) {
            if (hasVeinFace(state, face)) {
                result = result == null ? BOXES[face.getIndex()] : result.union(BOXES[face.getIndex()]);
            }
        }
        return result == null ? FULL_BLOCK_AABB : result;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (world.isRemote) {
            return;
        }
        int faces = faces(state);
        int kept = faces;
        for (EnumFacing face : EnumFacing.values()) {
            if (hasVeinFace(state, face) && !canAttachVeinTo(GenWorld.live(world), pos.offset(face), face)) {
                kept &= ~(1 << face.getIndex());
            }
        }
        if (kept == 0) {
            world.setBlockToAir(pos);
        } else if (kept != faces) {
            world.setBlockState(pos, of(kept));
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    /** One vein for each face. */
    @Override
    protected ItemStack getSilkTouchDrop(IBlockState state) {
        return new ItemStack(ModBlocks.SCULK_VEIN, Math.max(1, Integer.bitCount(faces(state))));
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(ModBlocks.SCULK_VEIN);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        IBlockState result = state;
        for (EnumFacing face : EnumFacing.HORIZONTALS) {
            result = result.withProperty(FACES[rotation.rotate(face).getIndex()], state.getValue(FACES[face.getIndex()]));
        }
        return result;
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        IBlockState result = state;
        for (EnumFacing face : EnumFacing.HORIZONTALS) {
            result = result.withProperty(FACES[mirror.mirror(face).getIndex()], state.getValue(FACES[face.getIndex()]));
        }
        return result;
    }

    /** Where a vein may go from a face, in the order they are tried. */
    private enum Spread {
        /** Another face of the same block space. */
        SAME_SPACE,
        /** The same face, one block further. */
        SAME_SIDE,
        /** Around the edge of the supporting block. */
        AROUND_EDGE;

        BlockPos target(BlockPos source, EnumFacing toward, EnumFacing face) {
            switch (this) {
                case SAME_SPACE:
                    return source;
                case SAME_SIDE:
                    return source.offset(toward);
                default:
                    return source.offset(toward).offset(face);
            }
        }

        EnumFacing targetFace(EnumFacing toward, EnumFacing face) {
            switch (this) {
                case SAME_SPACE:
                    return toward;
                case SAME_SIDE:
                    return face;
                default:
                    return toward.getOpposite();
            }
        }
    }

    /** Grows veins from every face of the source in every direction; returns whether one was placed. */
    public static boolean spreadAll(GenWorld level, BlockPos pos, IBlockState source, boolean worldGen) {
        return spreadFromAllFaces(level, pos, source, worldGen, false);
    }

    /** Same, but only to the other faces of the source's own block space. */
    public static boolean spreadInSameSpace(GenWorld level, BlockPos pos, IBlockState source, boolean worldGen) {
        return spreadFromAllFaces(level, pos, source, worldGen, true);
    }

    private static boolean spreadFromAllFaces(GenWorld level, BlockPos pos, IBlockState source, boolean worldGen, boolean sameSpaceOnly) {
        boolean placed = false;
        for (EnumFacing face : EnumFacing.values()) {
            for (EnumFacing toward : EnumFacing.values()) {
                placed |= spreadFromFace(level, pos, source, face, toward, worldGen, sameSpaceOnly);
            }
        }
        return placed;
    }

    /** Grows one vein from the given face, toward the first direction that has room for it. */
    public static boolean spreadFromFaceRandomly(GenWorld level, BlockPos pos, IBlockState source, EnumFacing face, Random random, boolean worldGen) {
        List<EnumFacing> directions = new ArrayList<>(java.util.Arrays.asList(EnumFacing.values()));
        Collections.shuffle(directions, random);
        for (EnumFacing toward : directions) {
            if (spreadFromFace(level, pos, source, face, toward, worldGen, false)) {
                return true;
            }
        }
        return false;
    }

    private static boolean spreadFromFace(GenWorld level, BlockPos pos, IBlockState source, EnumFacing face, EnumFacing toward,
                                          boolean worldGen, boolean sameSpaceOnly) {
        if (toward.getAxis() == face.getAxis()) {
            return false;
        }
        boolean fromVein = source.getBlock() instanceof BlockSculkVein;
        if (fromVein && (!hasVeinFace(source, face) || hasVeinFace(source, toward))) {
            return false;
        }
        for (Spread spread : Spread.values()) {
            BlockPos target = spread.target(pos, toward, face);
            EnumFacing targetFace = spread.targetFace(toward, face);
            IBlockState current = level.getBlockState(target);
            if (hasRoomForVein(level, pos, target, targetFace, current)) {
                IBlockState vein = withFace(current, level, target, targetFace);
                if (vein != null) {
                    return level.setBlockState(target, vein, 2);
                }
            }
            if (sameSpaceOnly) {
                break;
            }
        }
        return false;
    }

    private static boolean hasRoomForVein(GenWorld level, BlockPos source, BlockPos target, EnumFacing face, IBlockState current) {
        IBlockState support = level.getBlockState(target.offset(face));
        if (support.getBlock() == ModBlocks.SCULK || support.getBlock() == ModBlocks.SCULK_CATALYST || support.getBlock() == Blocks.PISTON_EXTENSION) {
            return false;
        }
        if (source.distanceSq(target) == 2.0D) {
            // The edge must be open for the vein to creep around it
            BlockPos corner = source.offset(face.getOpposite());
            if (level.isFaceSturdy(corner, face)) {
                return false;
            }
        }
        if (current.getMaterial() == Material.FIRE || current.getMaterial().isLiquid()) {
            return GenWorld.isWaterSource(current);
        }
        return current.getMaterial().isReplaceable() || GenWorld.isAir(current) || current.getBlock() instanceof BlockSculkVein;
    }

    /** The block with one more vein face, or null when it has that face already or when nothing holds it. */
    @Nullable
    public static IBlockState withFace(IBlockState current, GenWorld level, BlockPos pos, EnumFacing face) {
        BlockPos support = pos.offset(face);
        boolean isVein = current.getBlock() instanceof BlockSculkVein;
        if (isVein && hasVeinFace(current, face) || !canAttachVeinTo(level, support, face)) {
            return null;
        }
        return of((isVein ? faces(current) : 0) | 1 << face.getIndex());
    }

    @Override
    public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, GenWorld level, BlockPos originPos,
                                Random random, SculkSpreader spreader, boolean spreadVeins) {
        if (spreadVeins && this.attemptPlaceSculk(spreader, level, cursor.getPos(), random)) {
            return cursor.getCharge() - 1;
        }
        return random.nextInt(spreader.chargeDecayRate()) == 0 ? (int) Math.floor(cursor.getCharge() * 0.5F) : cursor.getCharge();
    }

    private boolean attemptPlaceSculk(SculkSpreader spreader, GenWorld level, BlockPos pos, Random random) {
        IBlockState veinState = level.getBlockState(pos);
        List<EnumFacing> dirs = new ArrayList<>();
        Collections.addAll(dirs, EnumFacing.values());
        Collections.shuffle(dirs, random);

        for (EnumFacing dir : dirs) {
            if (hasVeinFace(veinState, dir)) {
                BlockPos targetPos = pos.offset(dir);
                IBlockState targetState = level.getBlockState(targetPos);
                if (spreader.replaceableBlocks().test(targetState)) {
                    IBlockState sculkState = ModBlocks.SCULK.getDefaultState();
                    level.setBlockState(targetPos, sculkState, 3);
                    level.playSound(targetPos, ModSounds.SCULK_SPREAD, SoundCategory.BLOCKS, 1.0F, 1.0F);
                    spreadAll(level, targetPos, sculkState, spreader.isWorldGeneration());
                    for (EnumFacing d2 : EnumFacing.values()) {
                        if (d2 == dir.getOpposite()) {
                            continue;
                        }
                        BlockPos adj = targetPos.offset(d2);
                        IBlockState adjState = level.getBlockState(adj);
                        if (adjState.getBlock() instanceof BlockSculkVein) {
                            this.onDischarged(level, adjState, adj, random);
                        }
                    }
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void onDischarged(GenWorld level, IBlockState state, BlockPos pos, Random random) {
        if (!(state.getBlock() instanceof BlockSculkVein)) {
            return;
        }
        int faces = faces(state);
        for (EnumFacing dir : EnumFacing.values()) {
            if (hasVeinFace(state, dir) && level.getBlockState(pos.offset(dir)).getBlock() == ModBlocks.SCULK) {
                faces &= ~(1 << dir.getIndex());
            }
        }
        level.setBlockState(pos, faces == 0 ? Blocks.AIR.getDefaultState() : of(faces), 3);
    }

    /** Puts the vein on the face that the player looks at, or adds a face to an existing vein. */
    public static class VeinItem extends ItemBlock {
        public VeinItem(Block block) {
            super(block);
        }

        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos clicked, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
            IBlockState state = world.getBlockState(clicked);
            boolean here = state.getBlock().isReplaceable(world, clicked) && !(state.getBlock() instanceof BlockSculkVein && faces(state) == 63);
            BlockPos pos = here ? clicked : clicked.offset(facing);
            ItemStack stack = player.getHeldItem(hand);
            if (stack.isEmpty() || !player.canPlayerEdit(pos, facing, stack)) {
                return EnumActionResult.FAIL;
            }
            for (EnumFacing face : lookOrder(player, here ? null : facing.getOpposite())) {
                IBlockState placed = place(world, pos, face);
                if (placed != null) {
                    if (!world.setBlockState(pos, placed, 11)) {
                        return EnumActionResult.FAIL;
                    }
                    SoundType sound = placed.getBlock().getSoundType(placed, world, pos, player);
                    world.playSound(player, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
                    stack.shrink(1);
                    return EnumActionResult.SUCCESS;
                }
            }
            return EnumActionResult.FAIL;
        }

        /** A vein also takes the place of grass and other plants that a block can replace. */
        @Nullable
        private static IBlockState place(World world, BlockPos pos, EnumFacing face) {
            IBlockState existing = world.getBlockState(pos);
            if (existing.getBlock() instanceof BlockSculkVein || world.isAirBlock(pos) || GenWorld.isWaterSource(existing)) {
                return withFace(existing, GenWorld.live(world), pos, face);
            }
            return existing.getBlock().isReplaceable(world, pos) && !existing.getMaterial().isLiquid() && canAttachVeinTo(GenWorld.live(world), pos.offset(face), face) ? of(1 << face.getIndex()) : null;
        }

        /** The six directions, from the one the player looks at the most to its opposite. */
        private static List<EnumFacing> lookOrder(EntityPlayer player, @Nullable EnumFacing first) {
            float pitch = player.rotationPitch * 0.017453292F;
            float yaw = -player.rotationYaw * 0.017453292F;
            double y = -MathHelper.sin(pitch);
            double x = MathHelper.sin(yaw) * MathHelper.cos(pitch);
            double z = MathHelper.cos(yaw) * MathHelper.cos(pitch);
            List<EnumFacing> order = new ArrayList<>();
            Collections.addAll(order, EnumFacing.values());
            order.sort(java.util.Comparator.comparingDouble(f -> f == first ? -10.0D : -(f.getXOffset() * x + f.getYOffset() * y + f.getZOffset() * z)));
            return order;
        }

        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        @Override
        public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side, EntityPlayer player, ItemStack stack) {
            return true;
        }
    }
}

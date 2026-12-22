package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;
import java.util.function.BiConsumer;

public class BlockMangrovePropagule extends BlockBush implements IGrowable {
    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 4);
    public static final PropertyBool HANGING = PropertyBool.create("hanging");
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.25D, 0.0D, 0.25D, 0.75D, 0.75D, 0.75D);

    /** Wired in Phase F to grow a Mangrove tree. */
    public static BiConsumer<World, BlockPos> TREE_GROWER = (w, p) -> {};

    public BlockMangrovePropagule() {
        this.setSoundType(SoundType.PLANT);
        this.setDefaultState(this.blockState.getBaseState().withProperty(AGE, 0).withProperty(HANGING, false));
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE, HANGING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
                .withProperty(AGE, Math.min(4, meta & 7))
                .withProperty(HANGING, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE) | (state.getValue(HANGING) ? 8 : 0);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPE;
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return super.canSustainBush(state) || state.getBlock() == ModBlocks.MUD || state.getBlock() == Blocks.CLAY;
    }

    @Override
    public boolean canBlockStay(World worldIn, BlockPos pos, IBlockState state) {
        if (state.getValue(HANGING)) {
            return worldIn.getBlockState(pos.up()).getBlock() == ModBlocks.MANGROVE_LEAVES;
        }
        return super.canBlockStay(worldIn, pos, state);
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (!worldIn.isRemote) {
            super.updateTick(worldIn, pos, state, rand);
            if (state.getValue(HANGING)) {
                int age = state.getValue(AGE);
                if (age < 4 && rand.nextInt(7) == 0) {
                    worldIn.setBlockState(pos, state.withProperty(AGE, age + 1), 2);
                }
            } else if (worldIn.getLightFromNeighbors(pos.up()) >= 9 && rand.nextInt(7) == 0) {
                TREE_GROWER.accept(worldIn, pos);
            }
        }
    }

    @Override
    public boolean canGrow(World worldIn, BlockPos pos, IBlockState state, boolean isClient) {
        return !state.getValue(HANGING) || state.getValue(AGE) < 4;
    }

    @Override
    public boolean canUseBonemeal(World worldIn, Random rand, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World worldIn, Random rand, BlockPos pos, IBlockState state) {
        if (state.getValue(HANGING)) {
            int age = state.getValue(AGE);
            if (age < 4) {
                worldIn.setBlockState(pos, state.withProperty(AGE, age + 1), 2);
            }
        } else {
            TREE_GROWER.accept(worldIn, pos);
        }
    }
}

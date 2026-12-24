package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.world.feature.MangroveTree;
import fr.frostbreker.wildupdate.world.GenWorld;
import net.minecraftforge.event.terraingen.TerrainGen;
import net.minecraft.block.Block;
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

public class BlockMangrovePropagule extends BlockBush implements IGrowable {
    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 4);
    public static final PropertyBool HANGING = PropertyBool.create("hanging");
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.25D, 0.0D, 0.25D, 0.75D, 0.75D, 0.75D);

    private static final float BONE_MEAL_CHANCE = 0.45F;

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

    public static IBlockState hanging(int age) {
        return ModBlocks.MANGROVE_PROPAGULE.getDefaultState().withProperty(HANGING, true).withProperty(AGE, age);
    }

    public static boolean canLiveOn(IBlockState soil) {
        Block block = soil.getBlock();
        return block == Blocks.GRASS || block == Blocks.DIRT || block == Blocks.FARMLAND || block == Blocks.CLAY || block == ModBlocks.MUD
                || block == ModBlocks.MUDDY_MANGROVE_ROOTS;
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return canLiveOn(state);
    }

    /** A planted propagule first gets ready, then becomes a tree. The age of a planted one is 0 or 1. */
    private void growTree(World world, BlockPos pos, IBlockState state, Random random) {
        if (state.getValue(AGE) == 0) {
            world.setBlockState(pos, state.withProperty(AGE, 1), 4);
            return;
        }
        if (!TerrainGen.saplingGrowTree(world, random, pos)) {
            return;
        }
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 4);
        if (!MangroveTree.grow(GenWorld.live(world), random, pos)) {
            world.setBlockState(pos, state, 4);
        }
    }

    /** One that is not ripe gives nothing. */
    @Override
    public int quantityDropped(IBlockState state, int fortune, Random random) {
        return state.getValue(HANGING) && state.getValue(AGE) < 4 ? 0 : 1;
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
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
                if (age < 4) {
                    worldIn.setBlockState(pos, state.withProperty(AGE, age + 1), 2);
                }
            } else if (worldIn.getLightFromNeighbors(pos.up()) >= 9 && rand.nextInt(7) == 0) {
                this.growTree(worldIn, pos, state, rand);
            }
        }
    }

    @Override
    public boolean canGrow(World worldIn, BlockPos pos, IBlockState state, boolean isClient) {
        return !state.getValue(HANGING) || state.getValue(AGE) < 4;
    }

    @Override
    public boolean canUseBonemeal(World worldIn, Random rand, BlockPos pos, IBlockState state) {
        return state.getValue(HANGING) || rand.nextFloat() < BONE_MEAL_CHANCE;
    }

    @Override
    public void grow(World worldIn, Random rand, BlockPos pos, IBlockState state) {
        if (state.getValue(HANGING)) {
            int age = state.getValue(AGE);
            if (age < 4) {
                worldIn.setBlockState(pos, state.withProperty(AGE, age + 1), 2);
            }
        } else {
            this.growTree(worldIn, pos, state, rand);
        }
    }
}

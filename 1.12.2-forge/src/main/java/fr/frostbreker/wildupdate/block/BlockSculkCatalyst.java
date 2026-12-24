package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModCreativeTabs;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.tileentity.TileSculkCatalyst;
import fr.frostbreker.wildupdate.util.WildParticle;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockSculkCatalyst extends Block implements ITileEntityProvider {
    public static final PropertyBool BLOOM = PropertyBool.create("bloom");
    private static final int BLOOM_TICKS = 8;

    public BlockSculkCatalyst() {
        super(Material.GROUND, MapColor.BLACK);
        this.setHardness(3.0F);
        this.setResistance(5.0F);
        this.setLightLevel(6.0F / 15.0F);
        this.setHarvestLevel("hoe", 0);
        this.setSoundType(ModSounds.SOUND_TYPE_SCULK_CATALYST);
        this.setDefaultState(this.blockState.getBaseState().withProperty(BLOOM, false));
        this.setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, BLOOM);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(BLOOM, (meta & 1) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(BLOOM) ? 1 : 0;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return 5;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (!world.isRemote && state.getValue(BLOOM)) {
            world.setBlockState(pos, state.withProperty(BLOOM, false), 3);
        }
    }

    public static void bloom(World world, BlockPos pos, IBlockState state) {
        world.setBlockState(pos, state.withProperty(BLOOM, true), 3);
        world.scheduleUpdate(pos, state.getBlock(), BLOOM_TICKS);
        WildNetwork.sendParticles(world, WildParticle.SCULK_SOUL, pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D, 2, 0.2D, 0.0D, 0.2D, 0.0D);
        world.playSound(null, pos, ModSounds.SCULK_CATALYST_BLOOM, SoundCategory.BLOCKS, 2.0F, 0.6F + world.rand.nextFloat() * 0.4F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileSculkCatalyst();
    }
}

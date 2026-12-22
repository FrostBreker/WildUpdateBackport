package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.Random;

public class BlockMud extends Block {
    private static final AxisAlignedBB COLLISION_BOX = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.875D, 1.0D);
    private static final ResourceLocation POINTED_DRIPSTONE_ID = new ResourceLocation("cavesandcliffs", "pointed_dripstone");

    public BlockMud() {
        super(Material.GROUND, MapColor.CYAN_STAINED_HARDENED_CLAY);
        this.setHardness(0.5F);
        this.setResistance(2.5F);
        this.setSoundType(ModSounds.SOUND_TYPE_MUD);
        this.setHarvestLevel("shovel", 0);
        this.setTickRandomly(true);
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        return COLLISION_BOX;
    }

    @Override
    public void randomTick(World worldIn, BlockPos pos, IBlockState state, Random random) {
        if (!worldIn.isRemote && worldIn.provider.getDimension() != -1 && random.nextFloat() < 0.17578125F) {
            Block dripstone = ForgeRegistries.BLOCKS.getValue(POINTED_DRIPSTONE_ID);
            if (dripstone != null && dripstone != Blocks.AIR) {
                BlockPos below = pos.down();
                if (worldIn.getBlockState(below).isFullCube() && worldIn.getBlockState(below.down()).getBlock() == dripstone) {
                    worldIn.setBlockState(pos, Blocks.CLAY.getDefaultState(), 3);
                }
            }
        }
    }
}

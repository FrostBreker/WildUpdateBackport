package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModCreativeTabs;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A block that does not fill its space. */
public abstract class ShapedBlock extends Block {
    /** A plant that water cannot wash away: 1.12 has no waterlogged blocks. Pistons break it. */
    public static final Material WATER_PLANT = new BreakableMaterial(MapColor.BLACK);

    private static final class BreakableMaterial extends Material {
        private BreakableMaterial(MapColor color) {
            super(color);
            this.setNoPushMobility();
        }

        @Override
        public boolean isSolid() {
            return false;
        }

        @Override
        public boolean blocksLight() {
            return false;
        }

        @Override
        public boolean blocksMovement() {
            return true;
        }
    }

    protected ShapedBlock(Material material, MapColor color, float hardness, SoundType sound) {
        super(material, color);
        this.setHardness(hardness);
        this.setSoundType(sound);
        this.setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
    }

    protected static AxisAlignedBB box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new AxisAlignedBB(x0 / 16.0D, y0 / 16.0D, z0 / 16.0D, x1 / 16.0D, y1 / 16.0D, z1 / 16.0D);
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }
}

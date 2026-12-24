package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.entity.EntityTadpole;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.world.GenWorld;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

public class BlockFrogspawn extends Block {
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.09375D, 1.0D);

    public BlockFrogspawn() {
        super(Material.PLANTS);
        this.setHardness(0.0F);
        this.setSoundType(ModSounds.SOUND_TYPE_FROGSPAWN);
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPE;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        return canStay(worldIn, pos) && worldIn.isAirBlock(pos);
    }

    /** It floats on still water only. */
    private static boolean canStay(World world, BlockPos pos) {
        return GenWorld.isWaterSource(world.getBlockState(pos.down()));
    }

    @Override
    public void onEntityCollision(World worldIn, BlockPos pos, IBlockState state, Entity entityIn) {
        if (entityIn instanceof EntityFallingBlock && !worldIn.isRemote) {
            worldIn.destroyBlock(pos, false);
        }
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state) {
        int delay = 3600 + worldIn.rand.nextInt(8400);
        worldIn.scheduleUpdate(pos, this, delay);
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (!canStay(worldIn, pos)) {
            worldIn.destroyBlock(pos, false);
        }
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (!worldIn.isRemote) {
            if (!canStay(worldIn, pos)) {
                worldIn.destroyBlock(pos, false);
                return;
            }
            worldIn.setBlockToAir(pos);
            worldIn.playSound(null, pos, ModSounds.FROGSPAWN_HATCH, SoundCategory.BLOCKS, 1.0F, 1.0F);
            int count = 2 + rand.nextInt(4);
            for (int i = 0; i < count; i++) {
                EntityTadpole tadpole = new EntityTadpole(worldIn);
                tadpole.setPosition(pos.getX() + 0.2D + rand.nextDouble() * 0.6D, pos.getY() - 0.5D, pos.getZ() + 0.2D + rand.nextDouble() * 0.6D);
                tadpole.enablePersistence();
                worldIn.spawnEntity(tadpole);
            }
        }
    }
}

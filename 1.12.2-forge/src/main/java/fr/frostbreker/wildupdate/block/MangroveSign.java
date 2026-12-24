package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModCreativeTabs;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.BlockWallSign;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.Random;

/** The mangrove sign. */
public final class MangroveSign {
    private MangroveSign() {
    }

    /** Its own class, so that the renderer uses the texture of the wood. */
    public static class Tile extends TileEntitySign {
    }

    public static class Standing extends BlockStandingSign {
        public Standing() {
            this.setSoundType(SoundType.WOOD);
            this.disableStats();
            this.setHardness(1.0F);
        }

        @Override
        public TileEntity createNewTileEntity(World world, int meta) {
            return new Tile();
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return ModItems.MANGROVE_SIGN;
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(ModItems.MANGROVE_SIGN);
        }
    }

    public static class Wall extends BlockWallSign {
        public Wall() {
            this.setSoundType(SoundType.WOOD);
            this.disableStats();
            this.setHardness(1.0F);
        }

        @Override
        public TileEntity createNewTileEntity(World world, int meta) {
            return new Tile();
        }

        @Override
        public Item getItemDropped(IBlockState state, Random random, int fortune) {
            return ModItems.MANGROVE_SIGN;
        }

        @Override
        public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
            return new ItemStack(ModItems.MANGROVE_SIGN);
        }
    }

    /** Places the sign on the ground or on a wall and opens its text. */
    public static class SignItem extends Item {
        private final Block standing;
        private final Block wall;

        public SignItem(Block standing, Block wall) {
            this.standing = standing;
            this.wall = wall;
            this.setMaxStackSize(16);
            this.setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
        }

        @Override
        public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float x, float y, float z) {
            IBlockState clicked = world.getBlockState(pos);
            boolean replace = clicked.getBlock().isReplaceable(world, pos);
            if (facing == EnumFacing.DOWN || !clicked.getMaterial().isSolid() && !replace || replace && facing != EnumFacing.UP) {
                return EnumActionResult.FAIL;
            }
            BlockPos target = pos.offset(facing);
            ItemStack stack = player.getHeldItem(hand);
            if (!player.canPlayerEdit(target, facing, stack) || !this.standing.canPlaceBlockAt(world, target)) {
                return EnumActionResult.FAIL;
            }
            if (world.isRemote) {
                return EnumActionResult.SUCCESS;
            }
            target = replace ? target.down() : target;
            if (facing == EnumFacing.UP) {
                int rotation = MathHelper.floor((player.rotationYaw + 180.0F) * 16.0F / 360.0F + 0.5D) & 15;
                world.setBlockState(target, this.standing.getDefaultState().withProperty(BlockStandingSign.ROTATION, rotation), 11);
            } else {
                world.setBlockState(target, this.wall.getDefaultState().withProperty(BlockWallSign.FACING, facing), 11);
            }
            TileEntity tile = world.getTileEntity(target);
            if (tile instanceof TileEntitySign && !ItemBlock.setTileEntityNBT(world, player, target, stack)) {
                player.openEditSign((TileEntitySign) tile);
            }
            if (player instanceof EntityPlayerMP) {
                CriteriaTriggers.PLACED_BLOCK.trigger((EntityPlayerMP) player, target, stack);
            }
            if (!player.capabilities.isCreativeMode) {
                stack.shrink(1);
            }
            return EnumActionResult.SUCCESS;
        }
    }
}

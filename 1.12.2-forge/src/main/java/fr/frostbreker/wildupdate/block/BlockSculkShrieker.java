package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.tileentity.TileSculkShrieker;
import java.util.Random;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public class BlockSculkShrieker extends ShapedBlock implements ITileEntityProvider {
    public static final PropertyBool SHRIEKING = PropertyBool.create("shrieking");
    public static final PropertyBool CAN_SUMMON = PropertyBool.create("can_summon");
    private static final AxisAlignedBB COLLIDER = box(0, 0, 0, 16, 8, 16);

    public BlockSculkShrieker() {
        super(Material.GROUND, MapColor.BLACK, 3.0F, ModSounds.SOUND_TYPE_SCULK_SHRIEKER);
        this.setResistance(5.0F);
        this.setHarvestLevel("hoe", 0);
        this.setLightOpacity(0);
        this.setDefaultState(this.blockState.getBaseState().withProperty(SHRIEKING, false).withProperty(CAN_SUMMON, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHRIEKING, CAN_SUMMON);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(SHRIEKING, (meta & 1) != 0).withProperty(CAN_SUMMON, (meta & 2) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(SHRIEKING) ? 1 : 0) | (state.getValue(CAN_SUMMON) ? 2 : 0);
    }

    /** The outline is a full block, as in 1.19; only the lower half stops an entity. */
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return COLLIDER;
    }

    @Override
    protected boolean canSilkHarvest() {
        return true;
    }

    /** A shrieker that a player moves does not call wardens any more. */
    @Override
    public int damageDropped(IBlockState state) {
        return 0;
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
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        TileEntity tile = world instanceof WorldServer ? world.getTileEntity(pos) : null;
        if (tile instanceof TileSculkShrieker) {
            ((TileSculkShrieker) tile).tryShriek((WorldServer) world, TileSculkShrieker.tryGetPlayer(entity));
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (world instanceof WorldServer && state.getValue(SHRIEKING)) {
            world.setBlockState(pos, state.withProperty(SHRIEKING, false), 3);
            respond(world, pos, state);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (world instanceof WorldServer && state.getValue(SHRIEKING)) {
            respond(world, pos, state);
        }
        super.breakBlock(world, pos, state);
    }

    private static void respond(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileSculkShrieker) {
            ((TileSculkShrieker) tile).tryRespond((WorldServer) world, state);
        }
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileSculkShrieker();
    }
}

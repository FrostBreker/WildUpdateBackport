package fr.frostbreker.wildupdate.block;

import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.sculk.Vibrations;
import fr.frostbreker.wildupdate.tileentity.TileSculkSensor;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/** The strength of the signal lives in the block entity: a 1.12 block only has 16 values. */
public class BlockSculkSensor extends ShapedBlock implements ITileEntityProvider {
    public enum Phase implements IStringSerializable {
        INACTIVE("inactive"), ACTIVE("active"), COOLDOWN("cooldown");

        private final String name;

        Phase(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return this.name;
        }
    }

    public static final PropertyEnum<Phase> PHASE = PropertyEnum.create("sculk_sensor_phase", Phase.class);
    public static final int ACTIVE_TICKS = 40;
    private static final int COOLDOWN_TICKS = 1;
    private static final AxisAlignedBB SHAPE = box(0, 0, 0, 16, 8, 16);

    public BlockSculkSensor() {
        super(Material.GROUND, MapColor.CYAN, 1.5F, ModSounds.SOUND_TYPE_SCULK_SENSOR);
        this.setLightLevel(1.0F / 15.0F);
        this.setHarvestLevel("hoe", 0);
        this.setLightOpacity(0);
        this.setDefaultState(this.blockState.getBaseState().withProperty(PHASE, Phase.INACTIVE));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, PHASE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(PHASE, Phase.values()[meta % 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(PHASE).ordinal();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return SHAPE;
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
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        TileEntity tile = state.getValue(PHASE) == Phase.ACTIVE ? world.getTileEntity(pos) : null;
        return tile instanceof TileSculkSensor ? ((TileSculkSensor) tile).getPower() : 0;
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        TileEntity tile = state.getValue(PHASE) == Phase.ACTIVE ? world.getTileEntity(pos) : null;
        return tile instanceof TileSculkSensor ? ((TileSculkSensor) tile).getLastFrequency() : 0;
    }

    public static boolean canActivate(IBlockState state) {
        return state.getBlock() instanceof BlockSculkSensor && state.getValue(PHASE) == Phase.INACTIVE;
    }

    /** Whoever walks on the sensor sets it off at full strength, sneaking or not; a warden does not. */
    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        if (!world.isRemote && canActivate(world.getBlockState(pos)) && !(entity instanceof EntityWarden)) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileSculkSensor) {
                ((TileSculkSensor) tile).activate(entity, WildGameEvents.STEP.getVibrationFrequency(), 15);
            }
        }
    }

    public static void activate(@Nullable Entity cause, World world, BlockPos pos, IBlockState state) {
        world.setBlockState(pos, state.withProperty(PHASE, Phase.ACTIVE), 3);
        world.scheduleUpdate(pos, state.getBlock(), ACTIVE_TICKS);
        updateNeighbours(world, pos, state);
        if (world instanceof WorldServer) {
            Vibrations.onSensorClick((WorldServer) world, pos.toImmutable(), cause);
        }
        world.playSound(null, pos, ModSounds.SCULK_SENSOR_CLICKING, SoundCategory.BLOCKS, 1.0F, world.rand.nextFloat() * 0.2F + 0.8F);
    }

    private static void updateNeighbours(World world, BlockPos pos, IBlockState state) {
        world.notifyNeighborsOfStateChange(pos, state.getBlock(), false);
        world.notifyNeighborsOfStateChange(pos.down(), state.getBlock(), false);
        world.updateComparatorOutputLevel(pos, state.getBlock());
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (world.isRemote) {
            return;
        }
        if (state.getValue(PHASE) == Phase.ACTIVE) {
            world.setBlockState(pos, state.withProperty(PHASE, Phase.COOLDOWN), 3);
            world.scheduleUpdate(pos, this, COOLDOWN_TICKS);
            updateNeighbours(world, pos, state);
            world.playSound(null, pos, ModSounds.SCULK_SENSOR_CLICKING_STOP, SoundCategory.BLOCKS, 1.0F, world.rand.nextFloat() * 0.2F + 0.8F);
        } else if (state.getValue(PHASE) == Phase.COOLDOWN) {
            world.setBlockState(pos, state.withProperty(PHASE, Phase.INACTIVE), 3);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        if (state.getValue(PHASE) == Phase.ACTIVE) {
            world.notifyNeighborsOfStateChange(pos.down(), this, false);
        }
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileSculkSensor();
    }
}

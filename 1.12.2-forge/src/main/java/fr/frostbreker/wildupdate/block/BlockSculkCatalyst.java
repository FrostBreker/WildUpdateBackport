package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.Random;

public class BlockSculkCatalyst extends Block {
    public static final PropertyBool BLOOM = PropertyBool.create("bloom");

    public BlockSculkCatalyst() {
        super(Material.ROCK, MapColor.BLACK);
        this.setHardness(3.0F);
        this.setResistance(3.0F);
        this.setLightLevel(0.375F);
        this.setSoundType(ModSounds.SOUND_TYPE_SCULK_CATALYST);
        this.setDefaultState(this.blockState.getBaseState().withProperty(BLOOM, false));
        this.setCreativeTab(fr.frostbreker.wildupdate.init.ModCreativeTabs.WILD_UPDATE_TAB);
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
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (state.getValue(BLOOM)) {
            worldIn.setBlockState(pos, state.withProperty(BLOOM, false), 3);
        }
    }

    public static void bloomAndSpread(WorldServer world, BlockPos catalystPos, BlockPos deathPos, int xp) {
        IBlockState catState = world.getBlockState(catalystPos);
        if (catState.getBlock() == ModBlocks.SCULK_CATALYST) {
            world.setBlockState(catalystPos, catState.withProperty(BLOOM, true), 3);
            world.scheduleUpdate(catalystPos, ModBlocks.SCULK_CATALYST, 8);
            world.playSound(null, catalystPos, ModSounds.SCULK_CATALYST_BLOOM, SoundCategory.BLOCKS, 2.0F, 0.8F);
        }
        int radius = Math.min(5, 1 + xp / 3);
        Random rand = world.rand;
        for (int i = 0; i < xp * 2; i++) {
            BlockPos p = deathPos.add(rand.nextInt(radius * 2 + 1) - radius, rand.nextInt(3) - 1, rand.nextInt(radius * 2 + 1) - radius);
            IBlockState s = world.getBlockState(p);
            if (isSculkReplaceable(s)) {
                world.setBlockState(p, ModBlocks.SCULK.getDefaultState(), 3);
                if (world.isAirBlock(p.up())) {
                    if (rand.nextInt(14) == 0) {
                        world.setBlockState(p.up(), ModBlocks.SCULK_SENSOR.getDefaultState(), 3);
                    } else if (rand.nextInt(40) == 0) {
                        world.setBlockState(p.up(), ModBlocks.SCULK_SHRIEKER.getDefaultState(), 3);
                    } else if (rand.nextInt(3) == 0) {
                        world.setBlockState(p.up(), ModBlocks.SCULK_VEIN.getDefaultState(), 3);
                    }
                }
            }
        }
        WildNetwork.CHANNEL.sendToAllAround(
                new WildNetwork.PacketLevelEvent(WildNetwork.PacketLevelEvent.EVENT_SCULK_CHARGE, deathPos),
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), deathPos.getX(), deathPos.getY(), deathPos.getZ(), 32.0D)
        );
    }

    public static boolean isSculkReplaceable(IBlockState state) {
        Block b = state.getBlock();
        return b == Blocks.STONE || b == Blocks.DIRT || b == Blocks.GRASS || b == Blocks.GRAVEL
                || b == Blocks.SAND || b == Blocks.CLAY || b == Blocks.NETHERRACK || b == ModBlocks.MUD
                || (b.getRegistryName() != null && "cavesandcliffs".equals(b.getRegistryName().getNamespace())
                && b.getRegistryName().getPath().contains("deepslate"));
    }
}

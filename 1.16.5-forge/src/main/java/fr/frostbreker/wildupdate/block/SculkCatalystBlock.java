package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModParticles;
import fr.frostbreker.wildupdate.init.ModSounds;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.IWorldReader;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;
import java.util.Random;

public class SculkCatalystBlock extends ContainerBlock {
    public static final BooleanProperty PULSE = BooleanProperty.create("bloom");

    public SculkCatalystBlock(AbstractBlock.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PULSE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(PULSE);
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public int getExpDrop(BlockState state, IWorldReader level, BlockPos pos, int fortune, int silktouch) {
        return silktouch == 0 ? 5 : 0;
    }

    @Override
    public void tick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
        if (state.getValue(PULSE)) {
            level.setBlock(pos, state.setValue(PULSE, false), 3);
        }
    }

    public static void bloom(ServerWorld level, BlockPos pos, BlockState state, Random random) {
        level.setBlock(pos, state.setValue(PULSE, true), 3);
        level.getBlockTicks().scheduleTick(pos, state.getBlock(), 8);
        level.sendParticles(ModParticles.SCULK_SOUL.get(),
                pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D,
                2, 0.2D, 0.0D, 0.2D, 0.0D);
        level.playSound(null, pos, ModSounds.SCULK_CATALYST_BLOOM.get(), SoundCategory.BLOCKS,
                2.0F, 0.6F + random.nextFloat() * 0.4F);
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader level) {
        return new SculkCatalystTileEntity();
    }
}

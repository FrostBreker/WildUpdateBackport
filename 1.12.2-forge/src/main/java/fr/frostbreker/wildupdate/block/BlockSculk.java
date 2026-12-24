package fr.frostbreker.wildupdate.block;

import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModCreativeTabs;
import fr.frostbreker.wildupdate.init.ModSounds;
import fr.frostbreker.wildupdate.sculk.SculkBehaviour;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import fr.frostbreker.wildupdate.world.GenWorld;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public class BlockSculk extends Block implements SculkBehaviour {
    public BlockSculk() {
        super(Material.GROUND, MapColor.BLACK);
        this.setHardness(0.2F);
        this.setSoundType(ModSounds.SOUND_TYPE_SCULK);
        this.setHarvestLevel("hoe", 0);
        this.setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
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
        return 1;
    }

    @Override
    public boolean canChangeBlockStateOnSpread() {
        return false;
    }

    @Override
    public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, GenWorld level, BlockPos originPos, Random random, SculkSpreader spreader, boolean spreadVeins) {
        int charge = cursor.getCharge();
        if (charge == 0 || random.nextInt(spreader.chargeDecayRate()) != 0) {
            return charge;
        }
        BlockPos pos = cursor.getPos();
        boolean insideNoGrowth = GenWorld.closerThan(pos, originPos, spreader.noGrowthRadius());
        if (!insideNoGrowth && canPlaceGrowth(level, pos)) {
            int cost = spreader.growthSpawnCost();
            if (random.nextInt(cost) < charge) {
                IBlockState growth = randomGrowth(random, spreader.isWorldGeneration());
                level.setBlockState(pos.up(), growth, 3);
                level.playSound(pos, growth.getBlock().getSoundType(growth, level.world(), pos.up(), null).getPlaceSound(), SoundCategory.BLOCKS, 1.0F, 1.0F);
            }
            return Math.max(0, charge - cost);
        }
        if (random.nextInt(spreader.additionalDecayRate()) != 0) {
            return charge;
        }
        return charge - (insideNoGrowth ? 1 : getDecayPenalty(spreader, pos, originPos, charge));
    }

    private static int getDecayPenalty(SculkSpreader spreader, BlockPos pos, BlockPos originPos, int charge) {
        int noGrowth = spreader.noGrowthRadius();
        float distance = (float) Math.sqrt(pos.distanceSq(originPos)) - noGrowth;
        float reach = SculkSpreader.MAX_GROWTH_RATE_RADIUS - noGrowth;
        float factor = Math.min(1.0F, distance * distance / (reach * reach));
        return Math.max(1, (int) (charge * factor * 0.5F));
    }

    private static IBlockState randomGrowth(Random random, boolean worldGen) {
        return random.nextInt(SculkSpreader.SHRIEKER_PLACEMENT_RATE) == 0
                ? ModBlocks.SCULK_SHRIEKER.getDefaultState().withProperty(BlockSculkShrieker.CAN_SUMMON, worldGen)
                : ModBlocks.SCULK_SENSOR.getDefaultState();
    }

    private static boolean canPlaceGrowth(GenWorld level, BlockPos pos) {
        IBlockState above = level.getBlockState(pos.up());
        if (!GenWorld.isAir(above) && !GenWorld.isWaterSource(above)) {
            return false;
        }
        int existing = 0;
        for (BlockPos check : BlockPos.getAllInBoxMutable(pos.add(-4, 0, -4), pos.add(4, 2, 4))) {
            Block block = level.getBlockState(check).getBlock();
            if ((block == ModBlocks.SCULK_SENSOR || block == ModBlocks.SCULK_SHRIEKER) && ++existing > 2) {
                return false;
            }
        }
        return true;
    }
}

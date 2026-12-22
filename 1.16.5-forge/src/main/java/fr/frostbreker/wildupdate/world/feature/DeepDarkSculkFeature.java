package fr.frostbreker.wildupdate.world.feature;

import com.mojang.serialization.Codec;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.sculk.SculkSpreader;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.NoFeatureConfig;

import java.util.Random;

/**
 * Generates Deep Dark sculk patches (sculk, sculk_vein, sculk_catalyst, sculk_sensor,
 * sculk_shrieker[can_summon=true]) inside the 1.16.5 DeepDarkZone (Y 1-20).
 */
public class DeepDarkSculkFeature extends Feature<NoFeatureConfig> {
    public DeepDarkSculkFeature(Codec<NoFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(ISeedReader level, ChunkGenerator generator, Random random, BlockPos origin, NoFeatureConfig config) {
        if (!BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK)) {
            return false;
        }
        long seed = level.getSeed();
        if (!DeepDarkZone.isDeepDarkColumn(seed, origin.getX(), origin.getZ())) {
            return false;
        }

        boolean placedAny = false;
        for (int attempt = 0; attempt < 32; attempt++) {
            int x = origin.getX() + random.nextInt(16);
            int z = origin.getZ() + random.nextInt(16);
            // Scan the column for a cave floor: a random height alone almost always lands in solid stone, which left
            // the zone nearly bare compared with the 1.19 Deep Dark.
            BlockPos pos = null;
            int startY = DeepDarkZone.MIN_Y + 2 + random.nextInt(DeepDarkZone.MAX_Y - DeepDarkZone.MIN_Y - 2);
            for (int i = 0; i < DeepDarkZone.MAX_Y - DeepDarkZone.MIN_Y; i++) {
                int y = DeepDarkZone.MIN_Y + 1 + Math.floorMod(startY - DeepDarkZone.MIN_Y - 1 + i, DeepDarkZone.MAX_Y - DeepDarkZone.MIN_Y);
                BlockPos p = new BlockPos(x, y, z);
                if (level.getBlockState(p).isAir() && !level.getBlockState(p.below()).isAir()) {
                    pos = p;
                    break;
                }
            }
            if (pos == null) continue;
            BlockPos floor = pos.below();
            BlockState floorState = level.getBlockState(floor);
            if (!floorState.isFaceSturdy(level, floor, Direction.UP) || floorState.is(Blocks.BEDROCK)) continue;

            SculkSpreader spreader = SculkSpreader.createWorldGenSpreader();
            for (int c = 0; c < 10; c++) {
                spreader.addCursors(floor, 32);
            }
            for (int step = 0; step < 8; step++) {
                spreader.updateCursors(level, floor, random, true);
            }

            // Place catalyst and occasional shrieker/sensor on top
            if (random.nextFloat() < 0.25F && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, ModBlocks.SCULK_CATALYST.get().defaultBlockState(), 2);
            } else if (random.nextFloat() < 0.2F && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, ModBlocks.SCULK_SHRIEKER.get().defaultBlockState()
                        .setValue(SculkShriekerBlock.CAN_SUMMON, true), 2);
            } else if (random.nextFloat() < 0.35F && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, ModBlocks.SCULK_SENSOR.get().defaultBlockState(), 2);
            }
            placedAny = true;
        }
        return placedAny;
    }
}

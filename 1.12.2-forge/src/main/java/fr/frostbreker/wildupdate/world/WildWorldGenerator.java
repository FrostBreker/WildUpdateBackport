package fr.frostbreker.wildupdate.world;

import fr.frostbreker.wildupdate.world.feature.MangroveTree;
import fr.frostbreker.wildupdate.world.feature.MudDisk;
import fr.frostbreker.wildupdate.world.feature.SculkPatch;
import fr.frostbreker.wildupdate.world.feature.SculkVeinPatch;
import fr.frostbreker.wildupdate.world.structure.AncientCity;
import fr.frostbreker.wildupdate.world.structure.MansionAllays;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenLakes;
import net.minecraft.world.gen.feature.WorldGenLiquids;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Random;

/** Adds the Ancient Cities, the sculk and the mangroves to the chunks of the overworld. */
public class WildWorldGenerator implements IWorldGenerator {
    /** 1.19 tries 204 to 250 veins and 256 patches over 320 blocks of height: as many for each block of height. */
    private static final int VEINS = 20;
    private static final int PATCHES = 22;
    private static final int MANGROVES = 25;
    private static final int MUD_DISKS = 3;
    /** The roofs of the cities rise above the Deep Dark. */
    private static final int DRY_HEIGHT = DeepDarkZone.MAX_Y + 20;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
        if (world.provider.getDimension() != 0) {
            return;
        }
        GenWorld level = GenWorld.generating(world, chunkX, chunkZ);
        BlockPos corner = new BlockPos(chunkX * 16 + 8, 0, chunkZ * 16 + 8);
        AncientCity.generate(world, chunkX, chunkZ);
        MansionAllays.generate(world, random, chunkX, chunkZ);
        if (touchesDeepDark(world, corner)) {
            for (int i = 0; i < VEINS; i++) {
                BlockPos pos = randomPos(corner, random);
                if (DeepDarkZone.isDeepDark(world, pos)) {
                    SculkVeinPatch.grow(level, random, pos);
                }
            }
            for (int i = 0; i < PATCHES; i++) {
                BlockPos pos = randomPos(corner, random);
                if (DeepDarkZone.isDeepDark(world, pos)) {
                    SculkPatch.grow(level, random, pos, 0, 0);
                }
            }
        }
        if (world.getBiome(corner.add(8, 0, 8)) == BiomeMangroveSwamp.MANGROVE_SWAMP) {
            for (int i = 0; i < MUD_DISKS; i++) {
                MudDisk.place(level, random, ground(world, corner, random).down());
            }
            for (int i = 0; i < MANGROVES; i++) {
                MangroveTree.tryGrow(level, random, ground(world, corner, random));
            }
        }
    }

    private static BlockPos randomPos(BlockPos corner, Random random) {
        return corner.add(random.nextInt(16), DeepDarkZone.MIN_Y + random.nextInt(DeepDarkZone.MAX_Y + 1 - DeepDarkZone.MIN_Y), random.nextInt(16));
    }

    /** The first block over the ground, under the water. */
    private static BlockPos ground(World world, BlockPos corner, Random random) {
        return world.getTopSolidOrLiquidBlock(corner.add(random.nextInt(16), 0, random.nextInt(16)));
    }

    private static boolean touchesDeepDark(World world, BlockPos corner) {
        return DeepDarkZone.isDeepDark(world, corner.getX(), corner.getZ()) || DeepDarkZone.isDeepDark(world, corner.getX() + 15, corner.getZ())
                || DeepDarkZone.isDeepDark(world, corner.getX(), corner.getZ() + 15) || DeepDarkZone.isDeepDark(world, corner.getX() + 15, corner.getZ() + 15);
    }

    /** The Deep Dark of 1.19 has no springs and no lakes. Here those of the surface biome are placed again, without the deepest ones. */
    public static final class DryDeepDark {
        @SubscribeEvent
        public void onLake(PopulateChunkEvent.Populate event) {
            boolean water = event.getType() == PopulateChunkEvent.Populate.EventType.LAKE;
            BlockPos corner = new BlockPos(event.getChunkX() * 16 + 8, 0, event.getChunkZ() * 16 + 8);
            if (!water && event.getType() != PopulateChunkEvent.Populate.EventType.LAVA || !touchesDeepDark(event.getWorld(), corner)) {
                return;
            }
            event.setResult(Event.Result.DENY);
            Random random = event.getRand();
            int y = water ? random.nextInt(256) : random.nextInt(random.nextInt(248) + 8);
            if (y > DRY_HEIGHT && (water || y < event.getWorld().getSeaLevel() || random.nextInt(10) == 0)) {
                new WorldGenLakes(water ? Blocks.WATER : Blocks.LAVA).generate(event.getWorld(), random, corner.add(random.nextInt(16), y, random.nextInt(16)));
            }
        }

        @SubscribeEvent
        public void onSprings(DecorateBiomeEvent.Decorate event) {
            boolean water = event.getType() == DecorateBiomeEvent.Decorate.EventType.LAKE_WATER;
            BlockPos corner = event.getChunkPos().getBlock(8, 0, 8);
            if (!water && event.getType() != DecorateBiomeEvent.Decorate.EventType.LAKE_LAVA || !touchesDeepDark(event.getWorld(), corner)) {
                return;
            }
            event.setResult(Event.Result.DENY);
            Random random = event.getRand();
            Block liquid = water ? Blocks.FLOWING_WATER : Blocks.FLOWING_LAVA;
            for (int i = water ? 50 : 20; i > 0; i--) {
                int y = water ? random.nextInt(random.nextInt(248) + 8) : random.nextInt(random.nextInt(random.nextInt(240) + 8) + 8);
                if (y > DRY_HEIGHT) {
                    new WorldGenLiquids(liquid).generate(event.getWorld(), random, corner.add(random.nextInt(16), y, random.nextInt(16)));
                }
            }
        }
    }
}

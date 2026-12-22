package fr.frostbreker.wildupdate.world;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.BlockSculkCatalyst;
import fr.frostbreker.wildupdate.block.BlockSculkShrieker;
import fr.frostbreker.wildupdate.enchantment.EnchantmentSwiftSneak;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Random;

public class WildWorldGenerator implements IWorldGenerator {
    private static final ResourceLocation DEEPSLATE_BRICKS_ID = new ResourceLocation("cavesandcliffs", "deepslate_bricks");
    private static final ResourceLocation DEEPSLATE_TILES_ID = new ResourceLocation("cavesandcliffs", "deepslate_tiles");

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
        if (world.provider.getDimension() != 0) return;

        int baseX = chunkX * 16;
        int baseZ = chunkZ * 16;
        // Only the 2x2 chunk area starting at this chunk is loaded: everything is placed around its middle (+16) so that
        // no block touches another chunk, which would generate it in cascade (up to a stack overflow).
        int midX = baseX + 16;
        int midZ = baseZ + 16;
        Biome biome = world.getBiome(new BlockPos(midX, 64, midZ));

        // 1. Mangrove Swamp trees
        if (biome == BiomeMangroveSwamp.MANGROVE_SWAMP && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_MANGROVE_SWAMP)) {
            int count = 4 + random.nextInt(4);
            for (int i = 0; i < count; i++) {
                int x = baseX + 10 + random.nextInt(12);
                int z = baseZ + 10 + random.nextInt(12);
                BlockPos top = world.getTopSolidOrLiquidBlock(new BlockPos(x, 64, z));
                if (top.getY() >= 60 && top.getY() <= 72 && isMangroveGround(world.getBlockState(top.down()))) {
                    WorldGenMangroveTree.generate(world, top, random, random.nextFloat() < 0.7F);
                }
            }
        }

        // 2. Deep Dark underground sculk patches (Y 1-20)
        if (BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK)
                && DeepDarkZone.isDeepDarkColumn(world.getSeed(), midX, midZ)) {
            generateDeepDarkSculk(world, baseX, baseZ, random);

            // 3. Ancient City citadel (spacing 24 chunks)
            if (BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ANCIENT_CITY)
                    && Math.floorMod(chunkX, 24) == 7 && Math.floorMod(chunkZ, 24) == 7) {
                generateAncientCityCenter(world, new BlockPos(midX, 10, midZ), random);
            }
        }
    }

    /** Trees grow on soil, not on the logs and roots of another mangrove. */
    private static boolean isMangroveGround(IBlockState state) {
        return state.getBlock() == ModBlocks.MUD || state.getMaterial() == Material.GRASS || state.getMaterial() == Material.GROUND
                || state.getMaterial() == Material.SAND || state.getMaterial() == Material.CLAY;
    }

    private static void generateDeepDarkSculk(World world, int baseX, int baseZ, Random rand) {
        for (int attempt = 0; attempt < 32; attempt++) {
            int x = baseX + 8 + rand.nextInt(16);
            int z = baseZ + 8 + rand.nextInt(16);
            // Most of the layer is solid: look down the column for the floor of a cave.
            BlockPos pos = new BlockPos(x, 3 + rand.nextInt(16), z);
            while (pos.getY() > 2 && !(world.isAirBlock(pos) && !world.isAirBlock(pos.down()))) {
                pos = pos.down();
            }
            if (!world.isAirBlock(pos) || !BlockSculkCatalyst.isSculkReplaceable(world.getBlockState(pos.down()))) continue;
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz <= 5) {
                        BlockPos floor = pos.down().add(dx, 0, dz);
                        if (BlockSculkCatalyst.isSculkReplaceable(world.getBlockState(floor))) {
                            world.setBlockState(floor, ModBlocks.SCULK.getDefaultState(), 2);
                        }
                    }
                }
            }
            if (rand.nextFloat() < 0.2F) {
                world.setBlockState(pos, ModBlocks.SCULK_CATALYST.getDefaultState(), 2);
            } else if (rand.nextFloat() < 0.2F) {
                world.setBlockState(pos, ModBlocks.SCULK_SHRIEKER.getDefaultState().withProperty(BlockSculkShrieker.CAN_SUMMON, true), 2);
            } else if (rand.nextFloat() < 0.35F) {
                world.setBlockState(pos, ModBlocks.SCULK_SENSOR.getDefaultState(), 2);
            }
        }
    }

    private static void generateAncientCityCenter(World world, BlockPos center, Random rand) {
        Block bricks = ForgeRegistries.BLOCKS.getValue(DEEPSLATE_BRICKS_ID);
        if (bricks == null || bricks == Blocks.AIR) bricks = Blocks.STONEBRICK;
        Block tiles = ForgeRegistries.BLOCKS.getValue(DEEPSLATE_TILES_ID);
        if (tiles == null || tiles == Blocks.AIR) tiles = Blocks.OBSIDIAN;

        IBlockState brickState = bricks.getDefaultState();
        IBlockState tileState = tiles.getDefaultState();
        IBlockState reinforced = ModBlocks.REINFORCED_DEEPSLATE.getDefaultState();

        // Carve vaulted chamber 21x16x21 with Sculk border + deepslate-brick plaza + central portal frame + loot chests
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -10; dz <= 10; dz++) {
                boolean innerPlaza = Math.abs(dx) <= 6 && Math.abs(dz) <= 6;
                IBlockState floorBlock = innerPlaza
                        ? ((dx + dz) % 2 == 0 ? tileState : brickState)
                        : ModBlocks.SCULK.getDefaultState();
                world.setBlockState(center.add(dx, -1, dz), floorBlock, 2);
                int ceiling = 15 - (Math.abs(dx) + Math.abs(dz)) / 3;
                for (int dy = 0; dy <= ceiling; dy++) {
                    world.setBlockState(center.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }
        // Seal the chamber: lava and water of the caves around it would flow in
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                boolean outside = Math.abs(dx) == 11 || Math.abs(dz) == 11;
                int ceiling = 15 - (Math.abs(dx) + Math.abs(dz)) / 3;
                for (int dy = outside ? -1 : ceiling + 1; dy <= ceiling + 2; dy++) {
                    BlockPos p = center.add(dx, dy, dz);
                    if (world.getBlockState(p).getMaterial().isLiquid()) {
                        world.setBlockState(p, brickState, 2);
                    }
                }
            }
        }
        // Central Reinforced Deepslate portal frame (10 wide x 6 tall)
        for (int dx = -5; dx <= 5; dx++) {
            world.setBlockState(center.add(dx, 0, 0), reinforced, 2);
            world.setBlockState(center.add(dx, 6, 0), reinforced, 2);
        }
        for (int dy = 1; dy <= 5; dy++) {
            world.setBlockState(center.add(-5, dy, 0), reinforced, 2);
            world.setBlockState(center.add(5, dy, 0), reinforced, 2);
        }
        // Sculk Shrieker + Sensor + Loot Chests
        world.setBlockState(center.add(0, 0, 3), ModBlocks.SCULK_SHRIEKER.getDefaultState().withProperty(BlockSculkShrieker.CAN_SUMMON, true), 2);
        world.setBlockState(center.add(2, 0, 3), ModBlocks.SCULK_SENSOR.getDefaultState(), 2);
        placeAncientCityChest(world, center.add(-3, 0, 4), rand);
        placeAncientCityChest(world, center.add(3, 0, -4), rand);
    }

    private static void placeAncientCityChest(World world, BlockPos pos, Random rand) {
        world.setBlockState(pos, Blocks.CHEST.getDefaultState(), 2);
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityChest) {
            TileEntityChest chest = (TileEntityChest) te;
            chest.setInventorySlotContents(0, new ItemStack(ModItems.ECHO_SHARD, 1 + rand.nextInt(3)));
            chest.setInventorySlotContents(1, new ItemStack(ModItems.DISC_FRAGMENT_5, 1 + rand.nextInt(3)));
            if (rand.nextFloat() < 0.45F) {
                chest.setInventorySlotContents(2, ItemEnchantedBook.getEnchantedItemStack(
                        new EnchantmentData(EnchantmentSwiftSneak.SWIFT_SNEAK, 1 + rand.nextInt(3))));
            }
            if (rand.nextFloat() < 0.25F) {
                chest.setInventorySlotContents(3, new ItemStack(Items.GOLDEN_APPLE, 1, 1));
            }
            chest.setInventorySlotContents(4, new ItemStack(ModBlocks.SCULK_CATALYST, 1));
        }
    }
}

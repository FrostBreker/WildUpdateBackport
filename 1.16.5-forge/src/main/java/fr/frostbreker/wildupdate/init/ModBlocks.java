package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.FrogspawnBlock;
import fr.frostbreker.wildupdate.block.MangroveLeavesBlock;
import fr.frostbreker.wildupdate.block.MangrovePropaguleBlock;
import fr.frostbreker.wildupdate.block.MangroveRootsBlock;
import fr.frostbreker.wildupdate.block.MudBlock;
import fr.frostbreker.wildupdate.block.ReinforcedDeepslateBlock;
import fr.frostbreker.wildupdate.block.SculkBlock;
import fr.frostbreker.wildupdate.block.SculkCatalystBlock;
import fr.frostbreker.wildupdate.block.SculkSensorBlock;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.block.SculkVeinBlock;
import fr.frostbreker.wildupdate.block.WildStandingSignBlock;
import fr.frostbreker.wildupdate.block.WildWallSignBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.FlowerPotBlock;
import net.minecraft.block.PressurePlateBlock;
import net.minecraft.block.RotatedPillarBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.SoundType;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapDoorBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.WoodButtonBlock;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialColor;
import net.minecraft.entity.EntityType;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, WildUpdateMod.MOD_ID);

    public static final Material FROGLIGHT_MATERIAL = new Material.Builder(MaterialColor.NONE).build();
    public static final Material FROGSPAWN_MATERIAL = new Material.Builder(MaterialColor.WATER).noCollider().nonSolid().build();
    public static final Material SCULK_MATERIAL = new Material.Builder(MaterialColor.COLOR_BLACK).build();
    public static final Material SCULK_VEIN_MATERIAL = new Material.Builder(MaterialColor.COLOR_BLACK).noCollider().nonSolid().replaceable().build();

    // --- Mud family ---
    public static final RegistryObject<Block> MUD = BLOCKS.register("mud", () ->
            new MudBlock(AbstractBlock.Properties.copy(Blocks.DIRT)
                    .harvestTool(ToolType.SHOVEL)
                    .randomTicks()
                    .isValidSpawn(ModBlocks::always)
                    .isRedstoneConductor(ModBlocks::always)
                    .isViewBlocking(ModBlocks::always)
                    .isSuffocating(ModBlocks::always)
                    .sound(ModSounds.SOUND_TYPE_MUD)));

    public static final RegistryObject<Block> PACKED_MUD = BLOCKS.register("packed_mud", () ->
            new Block(AbstractBlock.Properties.copy(Blocks.DIRT)
                    .harvestTool(ToolType.PICKAXE)
                    .strength(1.0F, 3.0F)
                    .sound(ModSounds.SOUND_TYPE_PACKED_MUD)));

    public static final RegistryObject<Block> MUD_BRICKS = BLOCKS.register("mud_bricks", () ->
            new Block(AbstractBlock.Properties.of(Material.STONE, MaterialColor.TERRACOTTA_LIGHT_GRAY)
                    .harvestTool(ToolType.PICKAXE)
                    .requiresCorrectToolForDrops()
                    .strength(1.5F, 3.0F)
                    .sound(ModSounds.SOUND_TYPE_MUD_BRICKS)));

    public static final RegistryObject<Block> MUD_BRICK_SLAB = BLOCKS.register("mud_brick_slab", () ->
            new SlabBlock(AbstractBlock.Properties.of(Material.STONE, MaterialColor.COLOR_BROWN)
                    .harvestTool(ToolType.PICKAXE)
                    .requiresCorrectToolForDrops()
                    .strength(1.5F, 3.0F)
                    .sound(ModSounds.SOUND_TYPE_MUD_BRICKS)));

    public static final RegistryObject<Block> MUD_BRICK_STAIRS = BLOCKS.register("mud_brick_stairs", () ->
            new StairsBlock(() -> MUD_BRICKS.get().defaultBlockState(),
                    AbstractBlock.Properties.copy(MUD_BRICKS.get())));

    public static final RegistryObject<Block> MUD_BRICK_WALL = BLOCKS.register("mud_brick_wall", () ->
            new WallBlock(AbstractBlock.Properties.copy(MUD_BRICKS.get())));

    public static final RegistryObject<Block> MUDDY_MANGROVE_ROOTS = BLOCKS.register("muddy_mangrove_roots", () ->
            new RotatedPillarBlock(AbstractBlock.Properties.of(Material.DIRT, MaterialColor.PODZOL)
                    .harvestTool(ToolType.SHOVEL)
                    .strength(0.7F)
                    .sound(ModSounds.SOUND_TYPE_MUDDY_MANGROVE_ROOTS)));

    // --- Mangrove family ---
    public static final RegistryObject<Block> MANGROVE_PLANKS = BLOCKS.register("mangrove_planks", () ->
            new Block(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 20; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> MANGROVE_LOG = BLOCKS.register("mangrove_log", () ->
            new RotatedPillarBlock(AbstractBlock.Properties.of(Material.WOOD,
                    state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? MaterialColor.COLOR_RED : MaterialColor.PODZOL)
                    .harvestTool(ToolType.AXE)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> STRIPPED_MANGROVE_LOG = BLOCKS.register("stripped_mangrove_log", () ->
            new RotatedPillarBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> MANGROVE_WOOD = BLOCKS.register("mangrove_wood", () ->
            new RotatedPillarBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> STRIPPED_MANGROVE_WOOD = BLOCKS.register("stripped_mangrove_wood", () ->
            new RotatedPillarBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> MANGROVE_SLAB = BLOCKS.register("mangrove_slab", () ->
            new SlabBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 20; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> MANGROVE_STAIRS = BLOCKS.register("mangrove_stairs", () ->
            new StairsBlock(() -> MANGROVE_PLANKS.get().defaultBlockState(),
                    AbstractBlock.Properties.copy(MANGROVE_PLANKS.get())) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 20; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> MANGROVE_FENCE = BLOCKS.register("mangrove_fence", () ->
            new FenceBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 20; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> MANGROVE_FENCE_GATE = BLOCKS.register("mangrove_fence_gate", () ->
            new FenceGateBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)) {
                @Override public int getFlammability(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 20; }
                @Override public int getFireSpreadSpeed(BlockState s, IBlockReader w, BlockPos p, Direction f) { return 5; }
            });

    public static final RegistryObject<Block> MANGROVE_DOOR = BLOCKS.register("mangrove_door", () ->
            new DoorBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final RegistryObject<Block> MANGROVE_TRAPDOOR = BLOCKS.register("mangrove_trapdoor", () ->
            new TrapDoorBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .harvestTool(ToolType.AXE)
                    .strength(3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .isValidSpawn(ModBlocks::never)));

    public static final RegistryObject<Block> MANGROVE_BUTTON = BLOCKS.register("mangrove_button", () ->
            new WoodButtonBlock(AbstractBlock.Properties.of(Material.DECORATION)
                    .noCollission()
                    .strength(0.5F)
                    .sound(SoundType.WOOD)));

    public static final RegistryObject<Block> MANGROVE_PRESSURE_PLATE = BLOCKS.register("mangrove_pressure_plate", () ->
            new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING,
                    AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                            .noCollission()
                            .strength(0.5F)
                            .sound(SoundType.WOOD)));

    public static final RegistryObject<Block> MANGROVE_SIGN = BLOCKS.register("mangrove_sign", () ->
            new WildStandingSignBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .noCollission()
                    .strength(1.0F)
                    .sound(SoundType.WOOD), WildUpdateMod.MANGROVE_WOOD.woodType()));

    public static final RegistryObject<Block> MANGROVE_WALL_SIGN = BLOCKS.register("mangrove_wall_sign", () ->
            new WildWallSignBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .noCollission()
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .lootFrom(MANGROVE_SIGN), WildUpdateMod.MANGROVE_WOOD.woodType()));

    public static final RegistryObject<Block> MANGROVE_LEAVES = BLOCKS.register("mangrove_leaves", () ->
            new MangroveLeavesBlock(AbstractBlock.Properties.of(Material.LEAVES)
                    .harvestTool(ToolType.HOE)
                    .strength(0.2F)
                    .randomTicks()
                    .sound(SoundType.GRASS)
                    .noOcclusion()
                    .isValidSpawn(ModBlocks::ocelotOrParrot)
                    .isSuffocating(ModBlocks::never)
                    .isViewBlocking(ModBlocks::never)));

    public static final RegistryObject<Block> MANGROVE_PROPAGULE = BLOCKS.register("mangrove_propagule", () ->
            new MangrovePropaguleBlock(AbstractBlock.Properties.of(Material.PLANT)
                    .noCollission()
                    .randomTicks()
                    .instabreak()
                    .sound(SoundType.GRASS)));

    public static final RegistryObject<Block> POTTED_MANGROVE_PROPAGULE = BLOCKS.register("potted_mangrove_propagule", () ->
            new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, MANGROVE_PROPAGULE,
                    AbstractBlock.Properties.of(Material.DECORATION)
                            .instabreak()
                            .noOcclusion()));

    public static final RegistryObject<Block> MANGROVE_ROOTS = BLOCKS.register("mangrove_roots", () ->
            new MangroveRootsBlock(AbstractBlock.Properties.of(Material.WOOD, MaterialColor.PODZOL)
                    .harvestTool(ToolType.AXE)
                    .strength(0.7F)
                    .randomTicks()
                    .sound(ModSounds.SOUND_TYPE_MANGROVE_ROOTS)
                    .noOcclusion()
                    .isSuffocating(ModBlocks::never)
                    .isViewBlocking(ModBlocks::never)));

    // --- Froglights ---
    public static final RegistryObject<Block> OCHRE_FROGLIGHT = BLOCKS.register("ochre_froglight", () ->
            new RotatedPillarBlock(AbstractBlock.Properties.of(FROGLIGHT_MATERIAL, MaterialColor.SAND)
                    .strength(0.3F)
                    .lightLevel(state -> 15)
                    .sound(ModSounds.SOUND_TYPE_FROGLIGHT)));

    public static final RegistryObject<Block> VERDANT_FROGLIGHT = BLOCKS.register("verdant_froglight", () ->
            new RotatedPillarBlock(AbstractBlock.Properties.of(FROGLIGHT_MATERIAL, MaterialColor.COLOR_GREEN)
                    .strength(0.3F)
                    .lightLevel(state -> 15)
                    .sound(ModSounds.SOUND_TYPE_FROGLIGHT)));

    public static final RegistryObject<Block> PEARLESCENT_FROGLIGHT = BLOCKS.register("pearlescent_froglight", () ->
            new RotatedPillarBlock(AbstractBlock.Properties.of(FROGLIGHT_MATERIAL, MaterialColor.COLOR_PINK)
                    .strength(0.3F)
                    .lightLevel(state -> 15)
                    .sound(ModSounds.SOUND_TYPE_FROGLIGHT)));

    public static final RegistryObject<Block> FROGSPAWN = BLOCKS.register("frogspawn", () ->
            new FrogspawnBlock(AbstractBlock.Properties.of(FROGSPAWN_MATERIAL)
                    .instabreak()
                    .noOcclusion()
                    .noCollission()
                    .sound(ModSounds.SOUND_TYPE_FROGSPAWN)));

    // --- Reinforced Deepslate ---
    public static final RegistryObject<Block> REINFORCED_DEEPSLATE = BLOCKS.register("reinforced_deepslate", () ->
            new ReinforcedDeepslateBlock(AbstractBlock.Properties.of(Material.STONE, MaterialColor.STONE)
                    .sound(SoundType.STONE)
                    .strength(55.0F, 1200.0F)));

    // --- Phase D: Sculk family ---
    public static final RegistryObject<Block> SCULK = BLOCKS.register("sculk", () ->
            new SculkBlock(AbstractBlock.Properties.of(SCULK_MATERIAL)
                    .harvestTool(ToolType.HOE)
                    .strength(0.2F)
                    .sound(ModSounds.SOUND_TYPE_SCULK)));

    public static final RegistryObject<Block> SCULK_VEIN = BLOCKS.register("sculk_vein", () ->
            new SculkVeinBlock(AbstractBlock.Properties.of(SCULK_VEIN_MATERIAL)
                    .harvestTool(ToolType.HOE)
                    .strength(0.2F)
                    .noCollission()
                    .noOcclusion()
                    .sound(ModSounds.SOUND_TYPE_SCULK_VEIN)));

    public static final RegistryObject<Block> SCULK_CATALYST = BLOCKS.register("sculk_catalyst", () ->
            new SculkCatalystBlock(AbstractBlock.Properties.of(SCULK_MATERIAL)
                    .harvestTool(ToolType.HOE)
                    .strength(3.0F, 3.0F)
                    .lightLevel(state -> 6)
                    .sound(ModSounds.SOUND_TYPE_SCULK_CATALYST)));

    public static final RegistryObject<Block> SCULK_SHRIEKER = BLOCKS.register("sculk_shrieker", () ->
            new SculkShriekerBlock(AbstractBlock.Properties.of(SCULK_MATERIAL)
                    .harvestTool(ToolType.HOE)
                    .strength(3.0F, 3.0F)
                    .noOcclusion()
                    .sound(ModSounds.SOUND_TYPE_SCULK_SHRIEKER)));

    public static final RegistryObject<Block> SCULK_SENSOR = BLOCKS.register("sculk_sensor", () ->
            new SculkSensorBlock(AbstractBlock.Properties.of(SCULK_MATERIAL, MaterialColor.COLOR_CYAN)
                    .harvestTool(ToolType.HOE)
                    .strength(1.5F)
                    .noOcclusion()
                    .lightLevel(state -> 1)
                    .sound(ModSounds.SOUND_TYPE_SCULK_SENSOR)));

    private static boolean always(BlockState state, IBlockReader level, BlockPos pos) {
        return true;
    }

    private static boolean always(BlockState state, IBlockReader level, BlockPos pos, EntityType<?> type) {
        return true;
    }

    private static boolean never(BlockState state, IBlockReader level, BlockPos pos) {
        return false;
    }

    private static boolean never(BlockState state, IBlockReader level, BlockPos pos, EntityType<?> type) {
        return false;
    }

    private static boolean ocelotOrParrot(BlockState state, IBlockReader level, BlockPos pos, EntityType<?> type) {
        return type == EntityType.OCELOT || type == EntityType.PARROT;
    }

    private ModBlocks() {
    }
}

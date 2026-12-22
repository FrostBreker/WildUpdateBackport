package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.FlammableBlock;
import fr.frostbreker.wildupdate.block.FlammableFenceBlock;
import fr.frostbreker.wildupdate.block.FlammableFenceGateBlock;
import fr.frostbreker.wildupdate.block.FlammablePillarBlock;
import fr.frostbreker.wildupdate.block.FlammableSlabBlock;
import fr.frostbreker.wildupdate.block.FlammableStairBlock;
import fr.frostbreker.wildupdate.block.FrogspawnBlock;
import fr.frostbreker.wildupdate.block.MangroveLeavesBlock;
import fr.frostbreker.wildupdate.block.MangrovePropaguleBlock;
import fr.frostbreker.wildupdate.block.MangroveRootsBlock;
import fr.frostbreker.wildupdate.block.MudBlock;
import fr.frostbreker.wildupdate.block.ReinforcedDeepslateBlock;
import fr.frostbreker.wildupdate.block.SculkBlock;
import fr.frostbreker.wildupdate.block.SculkCatalystBlock;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.block.SculkVeinBlock;
import fr.frostbreker.wildupdate.block.WildStandingSignBlock;
import fr.frostbreker.wildupdate.block.WildWallSignBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WoodButtonBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, WildUpdateMod.MOD_ID);

    public static final Material FROGLIGHT_MATERIAL = new Material.Builder(MaterialColor.NONE).build();
    public static final Material FROGSPAWN_MATERIAL = new Material.Builder(MaterialColor.WATER).noCollider().nonSolid().build();

    // --- Mud family ---
    public static final RegistryObject<Block> MUD = BLOCKS.register("mud", () ->
            new MudBlock(BlockBehaviour.Properties.copy(Blocks.DIRT)
                    .color(MaterialColor.TERRACOTTA_CYAN)
                    .isValidSpawn(ModBlocks::always)
                    .isRedstoneConductor(ModBlocks::always)
                    .isViewBlocking(ModBlocks::always)
                    .isSuffocating(ModBlocks::always)
                    .sound(ModSounds.SOUND_TYPE_MUD)));

    public static final RegistryObject<Block> PACKED_MUD = BLOCKS.register("packed_mud", () ->
            new Block(BlockBehaviour.Properties.copy(Blocks.DIRT)
                    .strength(1.0F, 3.0F)
                    .sound(ModSounds.SOUND_TYPE_PACKED_MUD)));

    public static final RegistryObject<Block> MUD_BRICKS = BLOCKS.register("mud_bricks", () ->
            new Block(BlockBehaviour.Properties.of(Material.STONE, MaterialColor.TERRACOTTA_LIGHT_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(1.5F, 3.0F)
                    .sound(ModSounds.SOUND_TYPE_MUD_BRICKS)));

    public static final RegistryObject<Block> MUD_BRICK_SLAB = BLOCKS.register("mud_brick_slab", () ->
            new SlabBlock(BlockBehaviour.Properties.of(Material.STONE, MaterialColor.COLOR_BROWN)
                    .requiresCorrectToolForDrops()
                    .strength(1.5F, 3.0F)
                    .sound(ModSounds.SOUND_TYPE_MUD_BRICKS)));

    public static final RegistryObject<Block> MUD_BRICK_STAIRS = BLOCKS.register("mud_brick_stairs", () ->
            new StairBlock(() -> MUD_BRICKS.get().defaultBlockState(),
                    BlockBehaviour.Properties.copy(MUD_BRICKS.get())));

    public static final RegistryObject<Block> MUD_BRICK_WALL = BLOCKS.register("mud_brick_wall", () ->
            new WallBlock(BlockBehaviour.Properties.copy(MUD_BRICKS.get())));

    public static final RegistryObject<Block> MUDDY_MANGROVE_ROOTS = BLOCKS.register("muddy_mangrove_roots", () ->
            new RotatedPillarBlock(BlockBehaviour.Properties.of(Material.DIRT, MaterialColor.PODZOL)
                    .strength(0.7F)
                    .sound(ModSounds.SOUND_TYPE_MUDDY_MANGROVE_ROOTS)));

    // --- Mangrove family ---
    public static final RegistryObject<Block> MANGROVE_PLANKS = BLOCKS.register("mangrove_planks", () ->
            new FlammableBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD), 20, 5));

    public static final RegistryObject<Block> MANGROVE_LOG = BLOCKS.register("mangrove_log", () ->
            new FlammablePillarBlock(BlockBehaviour.Properties.of(Material.WOOD,
                    state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? MaterialColor.COLOR_RED : MaterialColor.PODZOL)
                    .strength(2.0F)
                    .sound(SoundType.WOOD), 5, 5));

    public static final RegistryObject<Block> STRIPPED_MANGROVE_LOG = BLOCKS.register("stripped_mangrove_log", () ->
            new FlammablePillarBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(2.0F)
                    .sound(SoundType.WOOD), 5, 5));

    public static final RegistryObject<Block> MANGROVE_WOOD = BLOCKS.register("mangrove_wood", () ->
            new FlammablePillarBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(2.0F)
                    .sound(SoundType.WOOD), 5, 5));

    public static final RegistryObject<Block> STRIPPED_MANGROVE_WOOD = BLOCKS.register("stripped_mangrove_wood", () ->
            new FlammablePillarBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(2.0F)
                    .sound(SoundType.WOOD), 5, 5));

    public static final RegistryObject<Block> MANGROVE_SLAB = BLOCKS.register("mangrove_slab", () ->
            new FlammableSlabBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD), 20, 5));

    public static final RegistryObject<Block> MANGROVE_STAIRS = BLOCKS.register("mangrove_stairs", () ->
            new FlammableStairBlock(() -> MANGROVE_PLANKS.get().defaultBlockState(),
                    BlockBehaviour.Properties.copy(MANGROVE_PLANKS.get()), 20, 5));

    public static final RegistryObject<Block> MANGROVE_FENCE = BLOCKS.register("mangrove_fence", () ->
            new FlammableFenceBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD), 20, 5));

    public static final RegistryObject<Block> MANGROVE_FENCE_GATE = BLOCKS.register("mangrove_fence_gate", () ->
            new FlammableFenceGateBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD), 20, 5));

    public static final RegistryObject<Block> MANGROVE_DOOR = BLOCKS.register("mangrove_door", () ->
            new DoorBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final RegistryObject<Block> MANGROVE_TRAPDOOR = BLOCKS.register("mangrove_trapdoor", () ->
            new TrapDoorBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .strength(3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .isValidSpawn(ModBlocks::never)));

    public static final RegistryObject<Block> MANGROVE_BUTTON = BLOCKS.register("mangrove_button", () ->
            new WoodButtonBlock(BlockBehaviour.Properties.of(Material.DECORATION)
                    .noCollission()
                    .strength(0.5F)
                    .sound(SoundType.WOOD)));

    public static final RegistryObject<Block> MANGROVE_PRESSURE_PLATE = BLOCKS.register("mangrove_pressure_plate", () ->
            new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING,
                    BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                            .noCollission()
                            .strength(0.5F)
                            .sound(SoundType.WOOD)));

    public static final RegistryObject<Block> MANGROVE_SIGN = BLOCKS.register("mangrove_sign", () ->
            new WildStandingSignBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .noCollission()
                    .strength(1.0F)
                    .sound(SoundType.WOOD), WildUpdateMod.MANGROVE_WOOD.woodType()));

    public static final RegistryObject<Block> MANGROVE_WALL_SIGN = BLOCKS.register("mangrove_wall_sign", () ->
            new WildWallSignBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.COLOR_RED)
                    .noCollission()
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .lootFrom(MANGROVE_SIGN), WildUpdateMod.MANGROVE_WOOD.woodType()));

    public static final RegistryObject<Block> MANGROVE_LEAVES = BLOCKS.register("mangrove_leaves", () ->
            new MangroveLeavesBlock(BlockBehaviour.Properties.of(Material.LEAVES)
                    .strength(0.2F)
                    .randomTicks()
                    .sound(SoundType.GRASS)
                    .noOcclusion()
                    .isValidSpawn(ModBlocks::ocelotOrParrot)
                    .isSuffocating(ModBlocks::never)
                    .isViewBlocking(ModBlocks::never)));

    public static final RegistryObject<Block> MANGROVE_PROPAGULE = BLOCKS.register("mangrove_propagule", () ->
            new MangrovePropaguleBlock(BlockBehaviour.Properties.of(Material.PLANT)
                    .noCollission()
                    .randomTicks()
                    .instabreak()
                    .sound(SoundType.GRASS)));

    public static final RegistryObject<Block> POTTED_MANGROVE_PROPAGULE = BLOCKS.register("potted_mangrove_propagule", () ->
            new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, MANGROVE_PROPAGULE,
                    BlockBehaviour.Properties.of(Material.DECORATION)
                            .instabreak()
                            .noOcclusion()));

    public static final RegistryObject<Block> MANGROVE_ROOTS = BLOCKS.register("mangrove_roots", () ->
            new MangroveRootsBlock(BlockBehaviour.Properties.of(Material.WOOD, MaterialColor.PODZOL)
                    .strength(0.7F)
                    .randomTicks()
                    .sound(ModSounds.SOUND_TYPE_MANGROVE_ROOTS)
                    .noOcclusion()
                    .isSuffocating(ModBlocks::never)
                    .isViewBlocking(ModBlocks::never)));

    // --- Froglights ---
    public static final RegistryObject<Block> OCHRE_FROGLIGHT = BLOCKS.register("ochre_froglight", () ->
            new RotatedPillarBlock(BlockBehaviour.Properties.of(FROGLIGHT_MATERIAL, MaterialColor.SAND)
                    .strength(0.3F)
                    .lightLevel(state -> 15)
                    .sound(ModSounds.SOUND_TYPE_FROGLIGHT)));

    public static final RegistryObject<Block> VERDANT_FROGLIGHT = BLOCKS.register("verdant_froglight", () ->
            new RotatedPillarBlock(BlockBehaviour.Properties.of(FROGLIGHT_MATERIAL, MaterialColor.GLOW_LICHEN)
                    .strength(0.3F)
                    .lightLevel(state -> 15)
                    .sound(ModSounds.SOUND_TYPE_FROGLIGHT)));

    public static final RegistryObject<Block> PEARLESCENT_FROGLIGHT = BLOCKS.register("pearlescent_froglight", () ->
            new RotatedPillarBlock(BlockBehaviour.Properties.of(FROGLIGHT_MATERIAL, MaterialColor.COLOR_PINK)
                    .strength(0.3F)
                    .lightLevel(state -> 15)
                    .sound(ModSounds.SOUND_TYPE_FROGLIGHT)));

    // --- Reinforced Deepslate ---
    public static final RegistryObject<Block> REINFORCED_DEEPSLATE = BLOCKS.register("reinforced_deepslate", () ->
            new ReinforcedDeepslateBlock(BlockBehaviour.Properties.of(Material.STONE, MaterialColor.DEEPSLATE)
                    .sound(SoundType.DEEPSLATE)
                    .strength(55.0F, 1200.0F)));

    // --- Frogspawn ---
    public static final RegistryObject<Block> FROGSPAWN = BLOCKS.register("frogspawn", () ->
            new FrogspawnBlock(BlockBehaviour.Properties.of(FROGSPAWN_MATERIAL)
                    .instabreak()
                    .noOcclusion()
                    .noCollission()
                    .sound(ModSounds.SOUND_TYPE_FROGSPAWN)));

    // --- Sculk family ---
    public static final RegistryObject<Block> SCULK = BLOCKS.register("sculk", () ->
            new SculkBlock(BlockBehaviour.Properties.of(Material.SCULK)
                    .strength(0.2F)
                    .sound(ModSounds.SOUND_TYPE_SCULK)));

    public static final RegistryObject<Block> SCULK_VEIN = BLOCKS.register("sculk_vein", () ->
            new SculkVeinBlock(BlockBehaviour.Properties.of(Material.SCULK)
                    .noCollission()
                    .strength(0.2F)
                    .sound(ModSounds.SOUND_TYPE_SCULK_VEIN)));

    public static final RegistryObject<Block> SCULK_CATALYST = BLOCKS.register("sculk_catalyst", () ->
            new SculkCatalystBlock(BlockBehaviour.Properties.of(Material.SCULK)
                    .strength(3.0F, 3.0F)
                    .lightLevel(state -> 6)
                    .sound(ModSounds.SOUND_TYPE_SCULK_CATALYST)));

    public static final RegistryObject<Block> SCULK_SHRIEKER = BLOCKS.register("sculk_shrieker", () ->
            new SculkShriekerBlock(BlockBehaviour.Properties.of(Material.SCULK, MaterialColor.COLOR_BLACK)
                    .strength(3.0F, 3.0F)
                    .sound(ModSounds.SOUND_TYPE_SCULK_SHRIEKER)));

    private static boolean always(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    private static boolean always(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
        return true;
    }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
        return false;
    }

    private static boolean ocelotOrParrot(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
        return type == EntityType.OCELOT || type == EntityType.PARROT;
    }

    private ModBlocks() {
    }
}

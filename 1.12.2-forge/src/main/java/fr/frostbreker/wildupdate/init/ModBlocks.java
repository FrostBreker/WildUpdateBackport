package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.block.BlockPottedPropagule;
import fr.frostbreker.wildupdate.block.MangroveSign;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.init.Blocks;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.BlockFrogspawn;
import fr.frostbreker.wildupdate.block.BlockMangroveLeaves;
import fr.frostbreker.wildupdate.block.BlockMangrovePropagule;
import fr.frostbreker.wildupdate.block.BlockMangroveRoots;
import fr.frostbreker.wildupdate.block.BlockMud;
import fr.frostbreker.wildupdate.block.BlockReinforcedDeepslate;
import fr.frostbreker.wildupdate.block.BlockSculk;
import fr.frostbreker.wildupdate.block.BlockSculkCatalyst;
import fr.frostbreker.wildupdate.block.BlockSculkSensor;
import fr.frostbreker.wildupdate.block.BlockSculkShrieker;
import fr.frostbreker.wildupdate.block.BlockSculkVein;
import fr.frostbreker.wildupdate.block.BlockWildButton;
import fr.frostbreker.wildupdate.block.BlockWildDoor;
import fr.frostbreker.wildupdate.block.BlockWildPillar;
import fr.frostbreker.wildupdate.block.BlockWildPressurePlate;
import fr.frostbreker.wildupdate.block.BlockWildSlab;
import fr.frostbreker.wildupdate.block.BlockWildStairs;
import fr.frostbreker.wildupdate.block.BlockWildTrapDoor;
import fr.frostbreker.wildupdate.block.BlockWildWall;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemLilyPad;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemSlab;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID)
public final class ModBlocks {
    private static final List<Block> BLOCKS = new ArrayList<>();
    private static final List<Item> ITEM_BLOCKS = new ArrayList<>();

    public static Block MUD;
    public static Block PACKED_MUD;
    public static Block MUD_BRICKS;
    public static BlockWildSlab MUD_BRICK_SLAB;
    public static BlockWildSlab MUD_BRICK_DOUBLE_SLAB;
    public static Block MUD_BRICK_STAIRS;
    public static Block MUD_BRICK_WALL;
    public static Block MUDDY_MANGROVE_ROOTS;

    public static Block MANGROVE_PLANKS;
    public static Block MANGROVE_LOG;
    public static Block STRIPPED_MANGROVE_LOG;
    public static Block MANGROVE_WOOD;
    public static Block STRIPPED_MANGROVE_WOOD;
    public static BlockWildSlab MANGROVE_SLAB;
    public static BlockWildSlab MANGROVE_DOUBLE_SLAB;
    public static Block MANGROVE_STAIRS;
    public static Block MANGROVE_FENCE;
    public static Block MANGROVE_FENCE_GATE;
    public static Block MANGROVE_DOOR;
    public static Item MANGROVE_DOOR_ITEM;
    public static Block MANGROVE_TRAPDOOR;
    public static Block MANGROVE_BUTTON;
    public static Block MANGROVE_PRESSURE_PLATE;
    public static Block MANGROVE_LEAVES;
    public static Block MANGROVE_PROPAGULE;
    public static Block MANGROVE_ROOTS;
    public static Block MANGROVE_SIGN;
    public static Block MANGROVE_WALL_SIGN;
    public static Block POTTED_MANGROVE_PROPAGULE;

    public static Block OCHRE_FROGLIGHT;
    public static Block VERDANT_FROGLIGHT;
    public static Block PEARLESCENT_FROGLIGHT;
    public static Block FROGSPAWN;
    public static Block REINFORCED_DEEPSLATE;
    public static Block SCULK;
    /** The four blocks of {@link BlockSculkVein}: none, floor, ceiling and both. */
    public static final Block[] SCULK_VEINS = new Block[4];
    /** The first of {@link #SCULK_VEINS}, the one with an item. */
    public static Block SCULK_VEIN;
    public static Block SCULK_CATALYST;
    public static Block SCULK_SHRIEKER;
    public static Block SCULK_SENSOR;

    private static boolean initialized = false;

    public static void init() {
        if (initialized) return;
        initialized = true;

        MUD = reg("mud", new BlockMud());
        PACKED_MUD = reg("packed_mud", simple(Material.GROUND, MapColor.DIRT, 1.0F, 3.0F, ModSounds.SOUND_TYPE_PACKED_MUD, "pickaxe", ModCreativeTabs.WILD_UPDATE_TAB));
        MUD_BRICKS = reg("mud_bricks", simple(Material.ROCK, MapColor.LIGHT_BLUE_STAINED_HARDENED_CLAY, 1.5F, 3.0F, ModSounds.SOUND_TYPE_MUD_BRICKS, "pickaxe", ModCreativeTabs.WILD_UPDATE_TAB));
        MUD_BRICK_SLAB = (BlockWildSlab) regNoItem("mud_brick_slab", new BlockWildSlab.Half(Material.ROCK, MapColor.BROWN, 1.5F, 3.0F, ModSounds.SOUND_TYPE_MUD_BRICKS, "pickaxe", () -> MUD_BRICK_SLAB));
        MUD_BRICK_DOUBLE_SLAB = (BlockWildSlab) regNoItem("mud_brick_double_slab", new BlockWildSlab.Double(Material.ROCK, MapColor.BROWN, 1.5F, 3.0F, ModSounds.SOUND_TYPE_MUD_BRICKS, "pickaxe", () -> MUD_BRICK_SLAB));
        ITEM_BLOCKS.add(new ItemSlab(MUD_BRICK_SLAB, MUD_BRICK_SLAB, MUD_BRICK_DOUBLE_SLAB).setRegistryName(MUD_BRICK_SLAB.getRegistryName()));
        MUD_BRICK_STAIRS = reg("mud_brick_stairs", new BlockWildStairs(MUD_BRICKS.getDefaultState()));
        MUD_BRICK_WALL = reg("mud_brick_wall", new BlockWildWall(MUD_BRICKS));
        MUDDY_MANGROVE_ROOTS = reg("muddy_mangrove_roots", new BlockWildPillar(Material.GROUND, MapColor.OBSIDIAN, 0.7F, 3.5F, ModSounds.SOUND_TYPE_MUDDY_MANGROVE_ROOTS, "shovel", ModCreativeTabs.WILD_UPDATE_TAB));

        MANGROVE_PLANKS = reg("mangrove_planks", simple(Material.WOOD, MapColor.RED, 2.0F, 3.0F, SoundType.WOOD, "axe", ModCreativeTabs.WILD_UPDATE_TAB));
        MANGROVE_LOG = reg("mangrove_log", new BlockWildPillar(Material.WOOD, MapColor.RED, 2.0F, 3.0F, SoundType.WOOD, "axe", ModCreativeTabs.WILD_UPDATE_TAB));
        STRIPPED_MANGROVE_LOG = reg("stripped_mangrove_log", new BlockWildPillar(Material.WOOD, MapColor.RED, 2.0F, 3.0F, SoundType.WOOD, "axe", ModCreativeTabs.WILD_UPDATE_TAB));
        MANGROVE_WOOD = reg("mangrove_wood", new BlockWildPillar(Material.WOOD, MapColor.RED, 2.0F, 3.0F, SoundType.WOOD, "axe", ModCreativeTabs.WILD_UPDATE_TAB));
        STRIPPED_MANGROVE_WOOD = reg("stripped_mangrove_wood", new BlockWildPillar(Material.WOOD, MapColor.RED, 2.0F, 3.0F, SoundType.WOOD, "axe", ModCreativeTabs.WILD_UPDATE_TAB));
        MANGROVE_SLAB = (BlockWildSlab) regNoItem("mangrove_slab", new BlockWildSlab.Half(Material.WOOD, MapColor.RED, 2.0F, 3.0F, SoundType.WOOD, "axe", () -> MANGROVE_SLAB));
        MANGROVE_DOUBLE_SLAB = (BlockWildSlab) regNoItem("mangrove_double_slab", new BlockWildSlab.Double(Material.WOOD, MapColor.RED, 2.0F, 3.0F, SoundType.WOOD, "axe", () -> MANGROVE_SLAB));
        ITEM_BLOCKS.add(new ItemSlab(MANGROVE_SLAB, MANGROVE_SLAB, MANGROVE_DOUBLE_SLAB).setRegistryName(MANGROVE_SLAB.getRegistryName()));
        MANGROVE_STAIRS = reg("mangrove_stairs", new BlockWildStairs(MANGROVE_PLANKS.getDefaultState()));
        MANGROVE_FENCE = reg("mangrove_fence", new BlockFence(Material.WOOD, MapColor.RED) {
            {
                this.setSoundType(SoundType.WOOD);
                this.setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
            }
        }.setHardness(2.0F).setResistance(3.0F));
        MANGROVE_FENCE_GATE = reg("mangrove_fence_gate", new BlockFenceGate(BlockPlanks.EnumType.OAK) {
            {
                this.setSoundType(SoundType.WOOD);
                this.setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
            }
        }.setHardness(2.0F).setResistance(3.0F));
        MANGROVE_DOOR = regNoItem("mangrove_door", new BlockWildDoor(() -> MANGROVE_DOOR_ITEM));
        MANGROVE_DOOR_ITEM = new ItemDoor(MANGROVE_DOOR).setRegistryName(WildUpdateMod.id("mangrove_door")).setTranslationKey("wildupdate.mangrove_door").setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB);
        ITEM_BLOCKS.add(MANGROVE_DOOR_ITEM);
        MANGROVE_TRAPDOOR = reg("mangrove_trapdoor", new BlockWildTrapDoor());
        MANGROVE_BUTTON = reg("mangrove_button", new BlockWildButton());
        MANGROVE_PRESSURE_PLATE = reg("mangrove_pressure_plate", new BlockWildPressurePlate());
        MANGROVE_LEAVES = reg("mangrove_leaves", new BlockMangroveLeaves());
        MANGROVE_PROPAGULE = reg("mangrove_propagule", new BlockMangrovePropagule());
        MANGROVE_ROOTS = reg("mangrove_roots", new BlockMangroveRoots());
        MANGROVE_SIGN = regNoItem("mangrove_sign", new MangroveSign.Standing());
        MANGROVE_WALL_SIGN = regNoItem("mangrove_wall_sign", new MangroveSign.Wall());
        MANGROVE_WALL_SIGN.setTranslationKey(WildUpdateMod.MOD_ID + ".mangrove_sign");
        POTTED_MANGROVE_PROPAGULE = regNoItem("potted_mangrove_propagule", new BlockPottedPropagule());

        OCHRE_FROGLIGHT = reg("ochre_froglight", new BlockWildPillar(Material.GLASS, MapColor.SAND, 0.3F, 0.3F, ModSounds.SOUND_TYPE_FROGLIGHT, null, ModCreativeTabs.WILD_UPDATE_TAB).setLightLevel(1.0F));
        VERDANT_FROGLIGHT = reg("verdant_froglight", new BlockWildPillar(Material.GLASS, MapColor.GREEN, 0.3F, 0.3F, ModSounds.SOUND_TYPE_FROGLIGHT, null, ModCreativeTabs.WILD_UPDATE_TAB).setLightLevel(1.0F));
        PEARLESCENT_FROGLIGHT = reg("pearlescent_froglight", new BlockWildPillar(Material.GLASS, MapColor.PINK, 0.3F, 0.3F, ModSounds.SOUND_TYPE_FROGLIGHT, null, ModCreativeTabs.WILD_UPDATE_TAB).setLightLevel(1.0F));
        FROGSPAWN = regNoItem("frogspawn", new BlockFrogspawn());
        ITEM_BLOCKS.add(new ItemLilyPad(FROGSPAWN).setRegistryName(FROGSPAWN.getRegistryName()));
        REINFORCED_DEEPSLATE = reg("reinforced_deepslate", new BlockReinforcedDeepslate());
        SCULK = reg("sculk", new BlockSculk());
        SCULK_VEIN = regNoItem("sculk_vein", new BlockSculkVein(false, false));
        ITEM_BLOCKS.add(new BlockSculkVein.VeinItem(SCULK_VEIN).setRegistryName(SCULK_VEIN.getRegistryName()));
        SCULK_VEINS[0] = SCULK_VEIN;
        SCULK_VEINS[1] = regNoItem("sculk_vein_down", new BlockSculkVein(true, false));
        SCULK_VEINS[2] = regNoItem("sculk_vein_up", new BlockSculkVein(false, true));
        SCULK_VEINS[3] = regNoItem("sculk_vein_down_up", new BlockSculkVein(true, true));
        for (Block vein : SCULK_VEINS) {
            vein.setTranslationKey(WildUpdateMod.MOD_ID + ".sculk_vein");
        }
        SCULK_CATALYST = reg("sculk_catalyst", new BlockSculkCatalyst());
        SCULK_SHRIEKER = reg("sculk_shrieker", new BlockSculkShrieker());
        SCULK_SENSOR = reg("sculk_sensor", new BlockSculkSensor());
    }

    /** The wood burns, feeds a furnace and stands in the recipes of the other mods. */
    public static void registerWood() {
        for (Block block : new Block[]{MANGROVE_PLANKS, MANGROVE_SLAB, MANGROVE_DOUBLE_SLAB, MANGROVE_STAIRS, MANGROVE_FENCE, MANGROVE_FENCE_GATE}) {
            Blocks.FIRE.setFireInfo(block, 5, 20);
        }
        for (Block block : new Block[]{MANGROVE_LOG, STRIPPED_MANGROVE_LOG, MANGROVE_WOOD, STRIPPED_MANGROVE_WOOD}) {
            Blocks.FIRE.setFireInfo(block, 5, 5);
            OreDictionary.registerOre("logWood", block);
            GameRegistry.addSmelting(block, new ItemStack(Items.COAL, 1, 1), 0.15F);
        }
        Blocks.FIRE.setFireInfo(MANGROVE_ROOTS, 5, 20);
        Blocks.FIRE.setFireInfo(MANGROVE_LEAVES, 30, 60);
        OreDictionary.registerOre("plankWood", MANGROVE_PLANKS);
        OreDictionary.registerOre("slabWood", MANGROVE_SLAB);
        OreDictionary.registerOre("stairWood", MANGROVE_STAIRS);
        OreDictionary.registerOre("fenceWood", MANGROVE_FENCE);
        OreDictionary.registerOre("fenceGateWood", MANGROVE_FENCE_GATE);
        OreDictionary.registerOre("doorWood", MANGROVE_DOOR_ITEM);
        OreDictionary.registerOre("treeLeaves", MANGROVE_LEAVES);
        OreDictionary.registerOre("treeSapling", MANGROVE_PROPAGULE);
    }

    private static Block simple(Material m, MapColor c, float h, float r, SoundType s, String tool, CreativeTabs tab) {
        Block b = new Block(m, c) {
            {
                this.setSoundType(s);
            }
        };
        b.setHardness(h);
        b.setResistance(r);
        if (tool != null) b.setHarvestLevel(tool, 0);
        b.setCreativeTab(tab);
        return b;
    }

    public static Block reg(String name, Block block) {
        regNoItem(name, block);
        ITEM_BLOCKS.add(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        return block;
    }

    public static Block regNoItem(String name, Block block) {
        block.setRegistryName(WildUpdateMod.id(name));
        block.setTranslationKey(WildUpdateMod.MOD_ID + "." + name);
        BLOCKS.add(block);
        return block;
    }

    @SubscribeEvent
    public static void onRegisterBlocks(RegistryEvent.Register<Block> event) {
        init();
        for (Block b : BLOCKS) {
            event.getRegistry().register(b);
        }
    }

    @SubscribeEvent
    public static void onRegisterItems(RegistryEvent.Register<Item> event) {
        init();
        for (Item i : ITEM_BLOCKS) {
            event.getRegistry().register(i);
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        ModelLoader.setCustomStateMapper(MANGROVE_FENCE_GATE, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(net.minecraft.block.BlockFenceGate.POWERED).build());
        ModelLoader.setCustomStateMapper(MANGROVE_DOOR, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(net.minecraft.block.BlockDoor.POWERED).build());
        ModelLoader.setCustomStateMapper(MANGROVE_LEAVES, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(net.minecraft.block.BlockLeaves.CHECK_DECAY, net.minecraft.block.BlockLeaves.DECAYABLE).build());
        ModelLoader.setCustomStateMapper(MANGROVE_SLAB, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(BlockWildSlab.VARIANT).build());
        ModelLoader.setCustomStateMapper(MANGROVE_DOUBLE_SLAB, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(BlockWildSlab.VARIANT, net.minecraft.block.BlockSlab.HALF).build());
        ModelLoader.setCustomStateMapper(MUD_BRICK_SLAB, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(BlockWildSlab.VARIANT).build());
        ModelLoader.setCustomStateMapper(MUD_BRICK_DOUBLE_SLAB, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(BlockWildSlab.VARIANT, net.minecraft.block.BlockSlab.HALF).build());
        ModelLoader.setCustomStateMapper(MUD_BRICK_WALL, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(net.minecraft.block.BlockWall.VARIANT).build());
        ModelLoader.setCustomStateMapper(MANGROVE_SIGN, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(net.minecraft.block.BlockStandingSign.ROTATION).build());
        ModelLoader.setCustomStateMapper(MANGROVE_WALL_SIGN, new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(net.minecraft.block.BlockWallSign.FACING).build());
        for (Item i : ITEM_BLOCKS) {
            ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
        }
    }

    private ModBlocks() {
    }
}

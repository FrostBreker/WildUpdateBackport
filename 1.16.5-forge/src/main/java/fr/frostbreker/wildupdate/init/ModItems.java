package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.item.GoatHornItem;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.item.DiscFragmentItem;
import fr.frostbreker.wildupdate.item.TadpoleBucketItem;
import fr.frostbreker.wildupdate.item.WildBlockItem;
import fr.frostbreker.wildupdate.item.WildBoatItem;
import fr.frostbreker.wildupdate.item.WildDoubleHighBlockItem;
import fr.frostbreker.wildupdate.item.WildLilyPadItem;
import fr.frostbreker.wildupdate.item.WildRecordItem;
import fr.frostbreker.wildupdate.item.WildSignItem;
import fr.frostbreker.wildupdate.item.WildSimpleItem;
import fr.frostbreker.wildupdate.item.WildSpawnEggItem;
import net.minecraft.block.Block;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.Rarity;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, WildUpdateMod.MOD_ID);

    // --- Mud family ---
    public static final RegistryObject<Item> MUD = blockItem("mud", ModBlocks.MUD, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 0);
    public static final RegistryObject<Item> PACKED_MUD = blockItem("packed_mud", ModBlocks.PACKED_MUD, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 0);
    public static final RegistryObject<Item> MUD_BRICKS = blockItem("mud_bricks", ModBlocks.MUD_BRICKS, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 0);
    public static final RegistryObject<Item> MUD_BRICK_SLAB = blockItem("mud_brick_slab", ModBlocks.MUD_BRICK_SLAB, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 0);
    public static final RegistryObject<Item> MUD_BRICK_STAIRS = blockItem("mud_brick_stairs", ModBlocks.MUD_BRICK_STAIRS, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 0);
    public static final RegistryObject<Item> MUD_BRICK_WALL = blockItem("mud_brick_wall", ModBlocks.MUD_BRICK_WALL, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 0);
    public static final RegistryObject<Item> MUDDY_MANGROVE_ROOTS = blockItem("muddy_mangrove_roots", ModBlocks.MUDDY_MANGROVE_ROOTS, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 0);

    // --- Mangrove family ---
    public static final RegistryObject<Item> MANGROVE_PLANKS = blockItem("mangrove_planks", ModBlocks.MANGROVE_PLANKS, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> MANGROVE_LOG = blockItem("mangrove_log", ModBlocks.MANGROVE_LOG, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> STRIPPED_MANGROVE_LOG = blockItem("stripped_mangrove_log", ModBlocks.STRIPPED_MANGROVE_LOG, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> MANGROVE_WOOD = blockItem("mangrove_wood", ModBlocks.MANGROVE_WOOD, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> STRIPPED_MANGROVE_WOOD = blockItem("stripped_mangrove_wood", ModBlocks.STRIPPED_MANGROVE_WOOD, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> MANGROVE_SLAB = blockItem("mangrove_slab", ModBlocks.MANGROVE_SLAB, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 150);
    public static final RegistryObject<Item> MANGROVE_STAIRS = blockItem("mangrove_stairs", ModBlocks.MANGROVE_STAIRS, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> MANGROVE_FENCE = blockItem("mangrove_fence", ModBlocks.MANGROVE_FENCE, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> MANGROVE_FENCE_GATE = blockItem("mangrove_fence_gate", ModBlocks.MANGROVE_FENCE_GATE, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> MANGROVE_DOOR = ITEMS.register("mangrove_door", () ->
            new WildDoubleHighBlockItem(ModBlocks.MANGROVE_DOOR.get(),
                    new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB),
                    WildUpdateMod.FEATURE_MANGROVE_SWAMP, 200));
    public static final RegistryObject<Item> MANGROVE_TRAPDOOR = blockItem("mangrove_trapdoor", ModBlocks.MANGROVE_TRAPDOOR, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> MANGROVE_BUTTON = blockItem("mangrove_button", ModBlocks.MANGROVE_BUTTON, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 100);
    public static final RegistryObject<Item> MANGROVE_PRESSURE_PLATE = blockItem("mangrove_pressure_plate", ModBlocks.MANGROVE_PRESSURE_PLATE, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);
    public static final RegistryObject<Item> MANGROVE_SIGN = ITEMS.register("mangrove_sign", () ->
            new WildSignItem(new Item.Properties().stacksTo(16).tab(ModCreativeTabs.WILD_UPDATE_TAB),
                    ModBlocks.MANGROVE_SIGN.get(), ModBlocks.MANGROVE_WALL_SIGN.get(),
                    WildUpdateMod.FEATURE_MANGROVE_SWAMP, 200));
    public static final RegistryObject<Item> MANGROVE_LEAVES = blockItem("mangrove_leaves", ModBlocks.MANGROVE_LEAVES, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 0);
    public static final RegistryObject<Item> MANGROVE_PROPAGULE = blockItem("mangrove_propagule", ModBlocks.MANGROVE_PROPAGULE, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 100);
    public static final RegistryObject<Item> MANGROVE_ROOTS = blockItem("mangrove_roots", ModBlocks.MANGROVE_ROOTS, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_MANGROVE_SWAMP, 300);

    // --- Froglights ---
    public static final RegistryObject<Item> OCHRE_FROGLIGHT = blockItem("ochre_froglight", ModBlocks.OCHRE_FROGLIGHT, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_FROG, 0);
    public static final RegistryObject<Item> VERDANT_FROGLIGHT = blockItem("verdant_froglight", ModBlocks.VERDANT_FROGLIGHT, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_FROG, 0);
    public static final RegistryObject<Item> PEARLESCENT_FROGLIGHT = blockItem("pearlescent_froglight", ModBlocks.PEARLESCENT_FROGLIGHT, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_FROG, 0);

    // --- Reinforced Deepslate ---
    public static final RegistryObject<Item> REINFORCED_DEEPSLATE = blockItem("reinforced_deepslate", ModBlocks.REINFORCED_DEEPSLATE, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_ANCIENT_CITY, 0);

    // --- Phase B: Items ---
    public static final RegistryObject<Item> ECHO_SHARD = ITEMS.register("echo_shard", () ->
            new WildSimpleItem(new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_ANCIENT_CITY));
    public static final RegistryObject<Item> DISC_FRAGMENT_5 = ITEMS.register("disc_fragment_5", () ->
            new DiscFragmentItem(new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_ANCIENT_CITY));
    public static final RegistryObject<Item> MUSIC_DISC_5 = ITEMS.register("music_disc_5", () ->
            new WildRecordItem(15, ModSounds.MUSIC_DISC_5,
                    new Item.Properties().stacksTo(1).tab(ModCreativeTabs.WILD_UPDATE_TAB).rarity(Rarity.RARE),
                    WildUpdateMod.FEATURE_ANCIENT_CITY));
    public static final RegistryObject<Item> RECOVERY_COMPASS = ITEMS.register("recovery_compass", () ->
            new WildSimpleItem(new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_ANCIENT_CITY));

    public static final RegistryObject<Item> GOAT_HORN = ITEMS.register("goat_horn", () ->
            new GoatHornItem(new Item.Properties().stacksTo(1).tab(ModCreativeTabs.WILD_UPDATE_TAB), null));

    // --- Boats & Chest Boats ---
    public static final RegistryObject<Item> MANGROVE_BOAT = boatItem("mangrove_boat", false, "mangrove", WildUpdateMod.FEATURE_MANGROVE_SWAMP);
    public static final RegistryObject<Item> OAK_CHEST_BOAT = boatItem("oak_chest_boat", true, "oak", null);
    public static final RegistryObject<Item> SPRUCE_CHEST_BOAT = boatItem("spruce_chest_boat", true, "spruce", null);
    public static final RegistryObject<Item> BIRCH_CHEST_BOAT = boatItem("birch_chest_boat", true, "birch", null);
    public static final RegistryObject<Item> JUNGLE_CHEST_BOAT = boatItem("jungle_chest_boat", true, "jungle", null);
    public static final RegistryObject<Item> ACACIA_CHEST_BOAT = boatItem("acacia_chest_boat", true, "acacia", null);
    public static final RegistryObject<Item> DARK_OAK_CHEST_BOAT = boatItem("dark_oak_chest_boat", true, "dark_oak", null);
    public static final RegistryObject<Item> MANGROVE_CHEST_BOAT = boatItem("mangrove_chest_boat", true, "mangrove", WildUpdateMod.FEATURE_MANGROVE_SWAMP);

    // --- Phase C: Passive mobs ---
    public static final RegistryObject<Item> FROGSPAWN = ITEMS.register("frogspawn", () ->
            new WildLilyPadItem(ModBlocks.FROGSPAWN.get(), new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_FROG));
    public static final RegistryObject<Item> TADPOLE_BUCKET = ITEMS.register("tadpole_bucket", () ->
            new TadpoleBucketItem(ModEntities.TADPOLE, () -> Fluids.WATER,
                    new Item.Properties().stacksTo(1).tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_FROG));
    public static final RegistryObject<Item> FROG_SPAWN_EGG = ITEMS.register("frog_spawn_egg", () ->
            new WildSpawnEggItem(ModEntities.FROG, 13661252, 16762748,
                    new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_FROG));
    public static final RegistryObject<Item> TADPOLE_SPAWN_EGG = ITEMS.register("tadpole_spawn_egg", () ->
            new WildSpawnEggItem(ModEntities.TADPOLE, 7164733, 1444352,
                    new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_FROG));
    public static final RegistryObject<Item> ALLAY_SPAWN_EGG = ITEMS.register("allay_spawn_egg", () ->
            new WildSpawnEggItem(ModEntities.ALLAY, 56063, 44543,
                    new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_ALLAY));

    // --- Phase D: Sculk family ---
    public static final RegistryObject<Item> SCULK = blockItem("sculk", ModBlocks.SCULK, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_SCULK, 0);
    public static final RegistryObject<Item> SCULK_VEIN = blockItem("sculk_vein", ModBlocks.SCULK_VEIN, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_SCULK, 0);
    public static final RegistryObject<Item> SCULK_CATALYST = blockItem("sculk_catalyst", ModBlocks.SCULK_CATALYST, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_SCULK, 0);
    public static final RegistryObject<Item> SCULK_SHRIEKER = blockItem("sculk_shrieker", ModBlocks.SCULK_SHRIEKER, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_SCULK, 0);
    public static final RegistryObject<Item> SCULK_SENSOR = blockItem("sculk_sensor", ModBlocks.SCULK_SENSOR, ModCreativeTabs.WILD_UPDATE_TAB, WildUpdateMod.FEATURE_SCULK, 0);

    // --- Phase E: Warden ---
    public static final RegistryObject<Item> WARDEN_SPAWN_EGG = ITEMS.register("warden_spawn_egg", () ->
            new WildSpawnEggItem(ModEntities.WARDEN, 1001033, 3790560,
                    new Item.Properties().tab(ModCreativeTabs.WILD_UPDATE_TAB), WildUpdateMod.FEATURE_WARDEN));

    private static RegistryObject<Item> boatItem(String name, boolean hasChest, String woodType, String featureId) {
        return ITEMS.register(name, () ->
                new WildBoatItem(hasChest, woodType, new Item.Properties().stacksTo(1).tab(ModCreativeTabs.WILD_UPDATE_TAB), featureId));
    }

    private static RegistryObject<Item> blockItem(String name, RegistryObject<Block> block, ItemGroup tab, String featureId, int burnTime) {
        return ITEMS.register(name, () -> new WildBlockItem(block.get(), new Item.Properties().tab(tab), featureId, burnTime));
    }

    private ModItems() {
    }
}

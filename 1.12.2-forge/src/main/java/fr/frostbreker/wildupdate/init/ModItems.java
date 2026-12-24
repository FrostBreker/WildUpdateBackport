package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.MangroveSign;
import fr.frostbreker.wildupdate.item.ItemRecoveryCompass;
import fr.frostbreker.wildupdate.item.ItemGoatHorn;
import fr.frostbreker.wildupdate.item.ItemTadpoleBucket;
import fr.frostbreker.wildupdate.item.ItemWildBoat;
import fr.frostbreker.wildupdate.item.ItemWildRecord;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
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
public final class ModItems {
    private static final List<Item> ITEMS = new ArrayList<>();

    public static Item ECHO_SHARD;
    public static Item DISC_FRAGMENT_5;
    public static Item MUSIC_DISC_5;
    public static Item RECOVERY_COMPASS;

    public static Item MANGROVE_BOAT;
    public static Item OAK_CHEST_BOAT;
    public static Item SPRUCE_CHEST_BOAT;
    public static Item BIRCH_CHEST_BOAT;
    public static Item JUNGLE_CHEST_BOAT;
    public static Item ACACIA_CHEST_BOAT;
    public static Item DARK_OAK_CHEST_BOAT;
    public static Item MANGROVE_CHEST_BOAT;
    public static Item TADPOLE_BUCKET;
    public static Item GOAT_HORN;
    public static Item MANGROVE_SIGN;

    private static boolean initialized = false;

    public static void init() {
        if (initialized) return;
        initialized = true;

        ECHO_SHARD = reg("echo_shard", new Item().setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB));
        DISC_FRAGMENT_5 = reg("disc_fragment_5", new Item().setCreativeTab(ModCreativeTabs.WILD_UPDATE_TAB));
        MUSIC_DISC_5 = reg("music_disc_5", new ItemWildRecord("5", ModSounds.MUSIC_DISC_5));
        RECOVERY_COMPASS = reg("recovery_compass", new ItemRecoveryCompass());

        MANGROVE_BOAT = reg("mangrove_boat", new ItemWildBoat(false, "mangrove"));
        OAK_CHEST_BOAT = reg("oak_chest_boat", new ItemWildBoat(true, "oak"));
        SPRUCE_CHEST_BOAT = reg("spruce_chest_boat", new ItemWildBoat(true, "spruce"));
        BIRCH_CHEST_BOAT = reg("birch_chest_boat", new ItemWildBoat(true, "birch"));
        JUNGLE_CHEST_BOAT = reg("jungle_chest_boat", new ItemWildBoat(true, "jungle"));
        ACACIA_CHEST_BOAT = reg("acacia_chest_boat", new ItemWildBoat(true, "acacia"));
        DARK_OAK_CHEST_BOAT = reg("dark_oak_chest_boat", new ItemWildBoat(true, "dark_oak"));
        MANGROVE_CHEST_BOAT = reg("mangrove_chest_boat", new ItemWildBoat(true, "mangrove"));
        TADPOLE_BUCKET = reg("tadpole_bucket", new ItemTadpoleBucket());
        ModBlocks.init();
        MANGROVE_SIGN = reg("mangrove_sign", new MangroveSign.SignItem(ModBlocks.MANGROVE_SIGN, ModBlocks.MANGROVE_WALL_SIGN));
        GOAT_HORN = reg("goat_horn", new ItemGoatHorn());
    }

    public static Item reg(String name, Item item) {
        item.setRegistryName(WildUpdateMod.id(name));
        item.setTranslationKey(WildUpdateMod.MOD_ID + "." + name);
        ITEMS.add(item);
        return item;
    }

    @SubscribeEvent
    public static void onRegisterItems(RegistryEvent.Register<Item> event) {
        init();
        for (Item i : ITEMS) {
            event.getRegistry().register(i);
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        for (Item i : ITEMS) {
            ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
        }
    }

    private ModItems() {
    }
}

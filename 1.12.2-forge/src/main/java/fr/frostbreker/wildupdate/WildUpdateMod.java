package fr.frostbreker.wildupdate;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.command.CommandWildUpdate;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import fr.frostbreker.wildupdate.event.WildBlockEvents;
import fr.frostbreker.wildupdate.event.WildEntityEvents;
import fr.frostbreker.wildupdate.event.WildGoatEvents;
import fr.frostbreker.wildupdate.event.WildPlayerEvents;
import fr.frostbreker.wildupdate.event.WildSculkEvents;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.item.ItemTadpoleBucket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import fr.frostbreker.wildupdate.proxy.CommonProxy;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import fr.frostbreker.wildupdate.tileentity.TileSculkCatalyst;
import fr.frostbreker.wildupdate.tileentity.TileSculkSensor;
import fr.frostbreker.wildupdate.tileentity.TileSculkShrieker;
import fr.frostbreker.wildupdate.world.WildWorldGenerator;
import fr.frostbreker.wildupdate.world.structure.MansionAllays;
import net.minecraft.block.BlockDispenser;
import net.minecraft.util.ResourceLocation;
import fr.frostbreker.wildupdate.block.MangroveSign;
import fr.frostbreker.wildupdate.init.ModBlocks;
import net.minecraft.world.GameRules;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
        modid = WildUpdateMod.MOD_ID,
        name = WildUpdateMod.NAME,
        version = WildUpdateMod.VERSION,
        dependencies = "required-after:frostbackport@[1.0.2,);required-after:cavesandcliffs@[1.0.2,)"
)
public class WildUpdateMod {
    public static final String MOD_ID = "wildupdate";
    public static final String NAME = "Wild Update Backport";
    public static final String VERSION = "1.0.0-1.12.2";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public static final String RULE_DO_WARDEN_SPAWNING = "doWardenSpawning";
    public static final String FEATURE_WARDEN = "wildupdate:warden";
    public static final String FEATURE_ALLAY = "wildupdate:allay";
    public static final String FEATURE_FROG = "wildupdate:frog";
    public static final String FEATURE_MANGROVE_SWAMP = "wildupdate:mangrove_swamp";
    public static final String FEATURE_DEEP_DARK = "wildupdate:deep_dark";
    public static final String FEATURE_ANCIENT_CITY = "wildupdate:ancient_city";
    public static final String FEATURE_SCULK = "wildupdate:sculk";

    @Mod.Instance(MOD_ID)
    public static WildUpdateMod instance;

    @SidedProxy(
            clientSide = "fr.frostbreker.wildupdate.proxy.ClientProxy",
            serverSide = "fr.frostbreker.wildupdate.proxy.CommonProxy"
    )
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        BackportCapabilities.registerFeature(FEATURE_WARDEN);
        BackportCapabilities.registerFeature(FEATURE_ALLAY);
        BackportCapabilities.registerFeature(FEATURE_FROG);
        BackportCapabilities.registerFeature(FEATURE_MANGROVE_SWAMP);
        BackportCapabilities.registerFeature(FEATURE_DEEP_DARK);
        BackportCapabilities.registerFeature(FEATURE_ANCIENT_CITY);
        BackportCapabilities.registerFeature(FEATURE_SCULK);

        WildNetwork.register();
        ModEntities.register();
        GameRegistry.registerTileEntity(TileSculkSensor.class, id("sculk_sensor"));
        GameRegistry.registerTileEntity(TileSculkShrieker.class, id("sculk_shrieker"));
        GameRegistry.registerTileEntity(MangroveSign.Tile.class, id("sign"));
        GameRegistry.registerTileEntity(TileSculkCatalyst.class, id("sculk_catalyst"));
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new WildBlockEvents());
        MinecraftForge.EVENT_BUS.register(new WildPlayerEvents());
        MinecraftForge.EVENT_BUS.register(new WildEntityEvents());
        MinecraftForge.EVENT_BUS.register(new WildSculkEvents());
        MinecraftForge.EVENT_BUS.register(new WildGoatEvents());
        WardenSpawnTracker.WARDEN_CHECK = e -> e instanceof EntityWarden;
        MinecraftForge.TERRAIN_GEN_BUS.register(new WildWorldGenerator.DryDeepDark());
        MinecraftForge.TERRAIN_GEN_BUS.register(new MansionAllays());
        ModBlocks.registerWood();
        WildBlockEvents.registerWaterBottleBehaviour();
        LootTableList.register(id("chests/ancient_city"));
        LootTableList.register(id("chests/ancient_city_ice_box"));
        GameRegistry.registerWorldGenerator(new WildWorldGenerator(), 10);
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(ModItems.TADPOLE_BUCKET, new ItemTadpoleBucket.Dispense());
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void onServerStarting(FMLServerStartingEvent event) {
        GameRules rules = event.getServer().getWorld(0).getGameRules();
        if (!rules.hasRule(RULE_DO_WARDEN_SPAWNING)) {
            rules.addGameRule(RULE_DO_WARDEN_SPAWNING, "true", GameRules.ValueType.BOOLEAN_VALUE);
        }
        event.registerServerCommand(new CommandWildUpdate());
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}

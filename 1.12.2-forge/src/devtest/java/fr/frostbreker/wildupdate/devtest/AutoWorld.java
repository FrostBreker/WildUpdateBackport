package fr.frostbreker.wildupdate.devtest;

import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.block.BlockSculkShrieker;
import fr.frostbreker.wildupdate.block.TileEntitySculkSensor;
import fr.frostbreker.wildupdate.effect.PotionDarkness;
import fr.frostbreker.wildupdate.entity.EntityAllay;
import fr.frostbreker.wildupdate.entity.EntityFrog;
import fr.frostbreker.wildupdate.entity.EntityTadpole;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import fr.frostbreker.wildupdate.entity.EntityWildBoat;
import fr.frostbreker.wildupdate.entity.EntityWildChestBoat;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import fr.frostbreker.wildupdate.world.BiomeMangroveSwamp;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

/**
 * Dev-only smoke test (source set devtest, run with -Pautoworld): creates a new world, audits the registries, runs
 * the sculk checks and visits the Mangrove Swamp, the Deep Dark zone and an Ancient City. Results go to the log with
 * the prefix "DEVTEST"; screenshots to run/screenshots/devtest-wu-N-label.png.
 */
@Mod(modid = "wildupdate_devtest", name = "Wild Update devtest", version = "1", clientSideOnly = true, dependencies = "required-after:wildupdate")
@Mod.EventBusSubscriber(modid = "wildupdate_devtest", value = Side.CLIENT)
public final class AutoWorld {
    private static final Logger LOG = LogManager.getLogger("wildupdate-devtest");
    private static final String NS = "wildupdate";
    private static final Deque<Runnable> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static boolean planned;
    private static int wait;
    private static int shot;

    public AutoWorld() {
    }

    @SubscribeEvent
    public static void onScreen(GuiScreenEvent.InitGuiEvent.Post event) {
        if (started || !(event.getGui() instanceof GuiMainMenu) || !Boolean.getBoolean("wildupdate.devtest.autoworld")) {
            return;
        }
        started = true;
        String name = "devtest-" + System.currentTimeMillis();
        WorldSettings settings = new WorldSettings(new Random().nextLong(), GameType.CREATIVE, true, false, WorldType.DEFAULT);
        settings.enableCommands();
        LOG.info("DEVTEST creating world {}", name);
        Minecraft.getMinecraft().launchIntegratedServer(name, name, settings);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !started) {
            return;
        }
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        List<EntityPlayerMP> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        EntityPlayerMP player = players.get(0);
        if (!planned) {
            planned = true;
            wait = 100;
            plan(player);
        }
        if (wait > 0) {
            wait--;
            return;
        }
        Runnable step = STEPS.poll();
        if (step == null) {
            return;
        }
        try {
            step.run();
        } catch (Throwable t) {
            LOG.error("DEVTEST step failed", t);
        }
        if (STEPS.isEmpty()) {
            LOG.info("DEVTEST DONE");
        }
    }

    private static void plan(EntityPlayerMP player) {
        WorldServer world = player.getServerWorld();
        run(player, "gamerule doDaylightCycle false");
        run(player, "gamerule doMobSpawning false");
        run(player, "gamerule doWeatherCycle false");
        STEPS.add(AutoWorld::audit);
        STEPS.add(() -> {
            // The arena must be loaded before it can be filled.
            player.capabilities.isFlying = true;
            player.sendPlayerAbilities();
            tp(player, 0.5, 202.5, -6.5, 0, 15);
            wait = 60;
        });
        STEPS.add(() -> showMobs(player, world));
        STEPS.add(() -> screenshot("mobs"));
        STEPS.add(() -> mudCheck(player, world));
        STEPS.add(() -> sensorCheck(player, world));
        STEPS.add(() -> catalystCheck(player, world));
        STEPS.add(() -> shriekerCheck(player, world));
        STEPS.add(() -> mangrove(player, world));
        STEPS.add(() -> deepDark(player, world));
    }

    private static boolean ours(ResourceLocation id) {
        return id != null && NS.equals(id.getNamespace());
    }

    // --- registries -------------------------------------------------------------------------------------------

    private static void audit() {
        Minecraft mc = Minecraft.getMinecraft();
        IBakedModel missing = mc.getRenderItem().getItemModelMesher().getModelManager().getMissingModel();
        List<String> noLang = new ArrayList<>();
        List<String> noModel = new ArrayList<>();
        int blocks = 0;
        int items = 0;
        for (Block b : ForgeRegistries.BLOCKS.getValuesCollection()) {
            if (!ours(b.getRegistryName())) {
                continue;
            }
            blocks++;
            for (IBlockState s : b.getBlockState().getValidStates()) {
                if (s.getRenderType() == net.minecraft.util.EnumBlockRenderType.MODEL
                        && mc.getBlockRendererDispatcher().getModelForState(s) == missing) {
                    noModel.add(s.toString());
                    break;
                }
            }
        }
        for (Item item : ForgeRegistries.ITEMS.getValuesCollection()) {
            if (!ours(item.getRegistryName())) {
                continue;
            }
            items++;
            ItemStack stack = new ItemStack(item);
            String key = item.getTranslationKey(stack) + ".name";
            if (!I18n.hasKey(key)) {
                noLang.add(key);
            }
            if (mc.getRenderItem().getItemModelWithOverrides(stack, null, null) == missing) {
                noModel.add("item " + item.getRegistryName());
            }
        }
        int entities = 0;
        for (ResourceLocation id : EntityList.getEntityNameList()) {
            if (!ours(id)) {
                continue;
            }
            entities++;
            String key = "entity." + EntityList.getTranslationName(id) + ".name";
            if (!I18n.hasKey(key)) {
                noLang.add(key);
            }
            Entity probe = mc.world == null ? null : EntityList.createEntityByIDFromName(id, mc.world);
            Object renderer = probe == null ? null : mc.getRenderManager().getEntityRenderObject(probe);
            LOG.info("DEVTEST renderer {} -> {}", id, renderer == null ? "MISSING" : renderer.getClass().getSimpleName());
        }
        if (!I18n.hasKey(PotionDarkness.DARKNESS.getName())) {
            noLang.add(PotionDarkness.DARKNESS.getName());
        }
        LOG.info("DEVTEST registry blocks={} items={} entities={}", blocks, items, entities);
        LOG.info("DEVTEST missing lang ({}): {}", noLang.size(), noLang);
        LOG.info("DEVTEST missing model ({}): {}", noModel.size(), noModel);
    }

    // --- showcase ---------------------------------------------------------------------------------------------

    private static void arena(EntityPlayerMP player, WorldServer world) {
        List<Entity> all = new ArrayList<>(world.loadedEntityList);
        for (Entity e : all) {
            if (!(e instanceof EntityPlayerMP)) {
                e.setDead();
            }
        }
        run(player, "fill -20 199 -20 20 199 20 minecraft:grass");
        run(player, "fill -20 200 -20 20 215 20 minecraft:air");
        run(player, "time set 6000");
    }

    private static void tp(EntityPlayerMP player, double x, double y, double z, float yaw, float pitch) {
        player.connection.setPlayerLocation(x, y, z, yaw, pitch);
    }

    private static void showMobs(EntityPlayerMP player, WorldServer world) {
        arena(player, world);
        tp(player, 0.5, 202.5, -6.5, 0, 15);
        spawn(world, new EntityWarden(world), -6, 200, 4, -1);
        spawn(world, new EntityAllay(world), -2, 201, 2, -1);
        spawn(world, new EntityFrog(world), 0, 200, 2, 0);
        spawn(world, new EntityFrog(world), 1.5, 200, 2, 1);
        spawn(world, new EntityFrog(world), 3, 200, 2, 2);
        world.setBlockState(new BlockPos(5, 199, 2), Blocks.WATER.getDefaultState(), 3);
        spawn(world, new EntityTadpole(world), 5.5, 199.2, 2.5, -1);
        spawn(world, new EntityWildBoat(world), -4, 200, -1, -1);
        spawn(world, new EntityWildChestBoat(world), 3, 200, -1, -1);
        wait = 60;
    }

    private static void spawn(WorldServer world, Entity e, double x, double y, double z, int variant) {
        e.setLocationAndAngles(x, y, z, 180, 0);
        if (e instanceof EntityLiving) {
            EntityLiving mob = (EntityLiving) e;
            mob.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(e)), null);
            mob.setNoAI(true);
        }
        if (e instanceof EntityFrog && variant >= 0) {
            ((EntityFrog) e).setVariant(variant);
        }
        world.spawnEntity(e);
    }

    // --- functional checks ------------------------------------------------------------------------------------

    private static void mudCheck(EntityPlayerMP player, WorldServer world) {
        arena(player, world);
        BlockPos dirt = new BlockPos(0, 200, 0);
        world.setBlockState(dirt, Blocks.DIRT.getDefaultState(), 3);
        ItemStack bottle = PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), PotionTypes.WATER);
        player.setHeldItem(EnumHand.MAIN_HAND, bottle);
        player.interactionManager.processRightClickBlock(player, world, bottle, EnumHand.MAIN_HAND, dirt, EnumFacing.UP, 0.5F, 1F, 0.5F);
        check("water bottle turns dirt into mud", world.getBlockState(dirt).getBlock() == ModBlocks.MUD);
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static int power(WorldServer world, BlockPos sensor) {
        TileEntity te = world.getTileEntity(sensor);
        return te instanceof TileEntitySculkSensor ? ((TileEntitySculkSensor) te).getPower() : -1;
    }

    private static boolean active(WorldServer world, BlockPos sensor) {
        return world.getBlockState(sensor).getValue(fr.frostbreker.wildupdate.block.BlockSculkSensor.ACTIVE);
    }

    private static void sensorCheck(EntityPlayerMP player, WorldServer world) {
        arena(player, world);
        BlockPos sensor = new BlockPos(0, 200, 0);
        world.setBlockState(sensor, ModBlocks.SCULK_SENSOR.getDefaultState(), 3);
        tp(player, 0.5, 200, -15.5, 0, 0);
        STEPS.addFirst(() -> {
            BlockPos far = new BlockPos(0, 200, 8);
            world.setBlockState(far, Blocks.STONE.getDefaultState(), 3);
            GameEventDispatcher.post(world, WildGameEvents.BLOCK_PLACE, far, player, Blocks.STONE.getDefaultState());
            STEPS.addFirst(() -> {
                LOG.info("DEVTEST sensor power at 8 blocks = {} active={} (1.19: 1)", power(world, sensor), active(world, sensor));
                check("sculk sensor hears a block placed 8 blocks away", active(world, sensor) && power(world, sensor) > 0);
                wait = 60;
                STEPS.addFirst(() -> {
                    BlockPos near = new BlockPos(1, 200, 0);
                    world.setBlockState(near, Blocks.STONE.getDefaultState(), 3);
                    GameEventDispatcher.post(world, WildGameEvents.BLOCK_PLACE, near, player, Blocks.STONE.getDefaultState());
                    STEPS.addFirst(() -> {
                        LOG.info("DEVTEST sensor power at 1 block = {} (1.19: 14)", power(world, sensor));
                        check("sculk sensor power at 1 block", power(world, sensor) >= 13);
                        wait = 60;
                        STEPS.addFirst(() -> {
                            BlockPos wool = new BlockPos(0, 200, 4);
                            world.setBlockState(wool, Blocks.WOOL.getDefaultState(), 3);
                            GameEventDispatcher.post(world, WildGameEvents.BLOCK_PLACE, wool, player, Blocks.WOOL.getDefaultState());
                            STEPS.addFirst(() -> check("placing wool is not heard", !active(world, sensor)));
                            wait = 15;
                        });
                    });
                    wait = 15;
                });
            });
            wait = 15;
        });
        wait = 5;
    }

    private static void catalystCheck(EntityPlayerMP player, WorldServer world) {
        arena(player, world);
        run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
        BlockPos cat = new BlockPos(0, 200, 0);
        world.setBlockState(cat, ModBlocks.SCULK_CATALYST.getDefaultState(), 3);
        EntityZombie zombie = new EntityZombie(world);
        zombie.setLocationAndAngles(3.5, 200, 0.5, 0, 0);
        zombie.setNoAI(true);
        world.spawnEntity(zombie);
        tp(player, 0.5, 206, -8.5, 0, 40);
        STEPS.addFirst(() -> {
            zombie.attackEntityFrom(DamageSource.causePlayerDamage(player), 1000);
            wait = 80;
            STEPS.addFirst(() -> {
                int sculk = 0;
                for (BlockPos p : BlockPos.getAllInBox(new BlockPos(-10, 195, -10), new BlockPos(10, 205, 10))) {
                    if (world.getBlockState(p).getBlock() == ModBlocks.SCULK) {
                        sculk++;
                    }
                }
                int orbs = world.getEntitiesWithinAABB(EntityXPOrb.class, new AxisAlignedBB(-10, 195, -10, 10, 210, 10)).size();
                LOG.info("DEVTEST catalyst: sculk blocks={} xp orbs={}", sculk, orbs);
                check("catalyst spreads sculk after a kill", sculk > 0);
                check("catalyst eats the xp orbs", orbs == 0);
                run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
                EntityZombie second = new EntityZombie(world);
                second.setLocationAndAngles(3.5, 200, 0.5, 0, 0);
                second.setNoAI(true);
                world.spawnEntity(second);
                second.attackEntityFrom(DamageSource.GENERIC, 1000);
                boolean spread = false;
                for (BlockPos p : BlockPos.getAllInBox(new BlockPos(-10, 198, -10), new BlockPos(10, 200, 10))) {
                    spread |= world.getBlockState(p).getBlock() == ModBlocks.SCULK;
                }
                check("catalyst spreads after a death without a player", spread);
                screenshot("catalyst");
            });
        });
        wait = 20;
    }

    private static void shriekerCheck(EntityPlayerMP player, WorldServer world) {
        arena(player, world);
        run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
        BlockPos pos = new BlockPos(0, 200, 0);
        world.setBlockState(pos, ModBlocks.SCULK_SHRIEKER.getDefaultState().withProperty(BlockSculkShrieker.CAN_SUMMON, true), 3);
        player.setGameType(GameType.SURVIVAL);
        tp(player, 0.5, 200, -6.5, 0, 0);
        WardenSpawnTracker.reset(player);
        WardenSpawnTracker.setWarningLevel(player, 3);
        STEPS.addFirst(() -> {
            BlockSculkShrieker.tryShriek(world, pos, player);
            check("world shrieker shrieks", world.getBlockState(pos).getValue(BlockSculkShrieker.SHRIEKING));
            LOG.info("DEVTEST warning level after shriek = {}", WardenSpawnTracker.getWarningLevel(player));
            wait = 220;
            STEPS.addFirst(() -> {
                int wardens = world.getEntities(EntityWarden.class, e -> true).size();
                check("4th warning summons a warden", wardens > 0);
                check("player gets darkness", player.isPotionActive(PotionDarkness.DARKNESS));
                tp(player, 0.5, 202, -10.5, 0, 10);
                STEPS.addFirst(() -> {
                    screenshot("warden-summoned");
                    player.setGameType(GameType.CREATIVE);
                    player.clearActivePotions();
                });
                wait = 20;
            });
        });
        wait = 5;
    }

    // --- world ------------------------------------------------------------------------------------------------

    private static void spectate(EntityPlayerMP player) {
        player.setGameType(GameType.SPECTATOR);
        player.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 99999, 0, false, false));
    }

    private static void mangrove(EntityPlayerMP player, WorldServer world) {
        Biome biome = BiomeMangroveSwamp.MANGROVE_SWAMP;
        BlockPos p = null;
        for (int r = 1000; r <= 6000 && p == null; r += 1000) {
            p = world.getBiomeProvider().findBiomePosition(0, 0, r, Collections.singletonList(biome), new Random(1));
        }
        LOG.info("DEVTEST biome mangrove_swamp at {}", p == null ? "NOT FOUND" : p);
        if (p == null) {
            return;
        }
        spectate(player);
        BlockPos at = p;
        tp(player, at.getX() + 0.5, 100, at.getZ() + 0.5, 0, 40);
        wait = 160;
        STEPS.addFirst(() -> {
            int ground = world.getHeight(at).getY();
            int floor = ground;
            while (floor > 40 && !world.getBlockState(new BlockPos(at.getX(), floor, at.getZ())).isFullCube()) {
                floor--;
            }
            LOG.info("DEVTEST biome at feet: {}", world.getBiome(at).getRegistryName());
            LOG.info("DEVTEST mod blocks near mangrove ground {}: {}", floor, count(world, new BlockPos(at.getX(), floor, at.getZ()), 40, 12));
            tp(player, at.getX() + 0.5, ground + 25, at.getZ() - 20.5, 0, 40);
            wait = 100;
            STEPS.addFirst(() -> screenshot("mangrove_swamp"));
        });
    }

    private static void deepDark(EntityPlayerMP player, WorldServer world) {
        long seed = world.getSeed();
        // An Ancient City centre is in a deep dark chunk with chunk coordinates = 7 mod 24.
        BlockPos city = null;
        BlockPos zone = null;
        for (int cx = -40 * 24 + 7; cx <= 40 * 24 && city == null; cx += 24) {
            for (int cz = -40 * 24 + 7; cz <= 40 * 24; cz += 24) {
                if (DeepDarkZone.isDeepDarkColumn(seed, (cx << 4) + 16, (cz << 4) + 16)) {
                    city = new BlockPos((cx << 4) + 16, 10, (cz << 4) + 16);
                    break;
                }
            }
        }
        for (int r = 0; r < 4000 && zone == null; r += 64) {
            for (int x = -r; x <= r && zone == null; x += 64) {
                for (int z = -r; z <= r; z += 64) {
                    if ((Math.abs(x) == r || Math.abs(z) == r) && DeepDarkZone.isDeepDarkColumn(seed, x, z)
                            && DeepDarkZone.isDeepDarkColumn(seed, x + 32, z + 32) && DeepDarkZone.isDeepDarkColumn(seed, x - 32, z - 32)) {
                        zone = new BlockPos(x, 10, z);
                        break;
                    }
                }
            }
        }
        LOG.info("DEVTEST deep dark zone at {}, ancient city centre expected at {}", zone, city);
        spectate(player);
        if (zone != null) {
            BlockPos p = zone;
            tp(player, p.getX() + 0.5, 10, p.getZ() + 0.5, 0, 20);
            wait = 160;
            STEPS.addFirst(() -> {
                LOG.info("DEVTEST mod blocks in deep dark near {}: {}", p, count(world, p, 40, 10));
                Map<String, Integer> caves = new TreeMap<>();
                for (BlockPos q : BlockPos.getAllInBox(p.add(-64, -9, -64), p.add(64, 50, 64))) {
                    if (world.isBlockLoaded(q)) {
                        ResourceLocation n = world.getBlockState(q).getBlock().getRegistryName();
                        if (n != null && "cavesandcliffs".equals(n.getNamespace())) {
                            caves.merge(n.getPath(), 1, Integer::sum);
                        }
                    }
                }
                LOG.info("DEVTEST caves and cliffs blocks: {}", caves);
                check("caves and cliffs generates deepslate and copper", caves.containsKey("deepslate") && caves.containsKey("copper_ore"));
                STEPS.addFirst(() -> screenshot("deep_dark"));
            });
        }
        if (city != null) {
            BlockPos c = city;
            STEPS.add(() -> {
                tp(player, c.getX() + 0.5, 30, c.getZ() + 0.5, 0, 60);
                wait = 200;
                STEPS.addFirst(() -> {
                    Map<String, Integer> counts = count(world, c, 48, 20);
                    LOG.info("DEVTEST ancient city blocks near {}: {}", c, counts);
                    int chests = 0;
                    for (BlockPos q : BlockPos.getAllInBox(c.add(-48, -10, -48), c.add(48, 20, 48))) {
                        if (world.isBlockLoaded(q) && world.getTileEntity(q) instanceof TileEntityChest) {
                            chests++;
                            LOG.info("DEVTEST chest {} loot={}", q, ((TileEntityChest) world.getTileEntity(q)).getLootTable());
                        }
                    }
                    LOG.info("DEVTEST ancient city chests={}", chests);
                    check("ancient city found with blocks", counts.getOrDefault("wildupdate:reinforced_deepslate", 0) > 0);
                    STEPS.addFirst(() -> screenshot("ancient_city"));
                });
            });
        }
    }

    private static Map<String, Integer> count(WorldServer world, BlockPos c, int r, int h) {
        Map<String, Integer> counts = new TreeMap<>();
        for (BlockPos q : BlockPos.getAllInBox(c.add(-r, -h, -r), c.add(r, h, r))) {
            if (!world.isBlockLoaded(q)) {
                continue;
            }
            ResourceLocation n = world.getBlockState(q).getBlock().getRegistryName();
            if (ours(n)) {
                counts.merge(n.toString(), 1, Integer::sum);
            }
        }
        return counts;
    }

    // --- helpers ----------------------------------------------------------------------------------------------

    private static void screenshot(String label) {
        int n = ++shot;
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            mc.gameSettings.hideGUI = true;
            mc.ingameGUI.getChatGUI().clearChatMessages(false);
        });
        STEPS.addFirst(() -> mc.addScheduledTask(() -> {
            ScreenShotHelper.saveScreenshot(mc.gameDir, "devtest-wu-" + n + "-" + label + ".png", mc.displayWidth,
                    mc.displayHeight, mc.getFramebuffer());
            LOG.info("DEVTEST screenshot {} {}", n, label);
            mc.gameSettings.hideGUI = false;
        }));
        wait = Math.max(wait, 5);
    }

    private static void check(String name, boolean ok) {
        LOG.info("DEVTEST check {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void run(EntityPlayerMP player, String command) {
        player.getServer().getCommandManager().executeCommand(player, command);
    }
}

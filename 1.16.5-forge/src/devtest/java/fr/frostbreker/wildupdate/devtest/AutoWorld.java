package fr.frostbreker.wildupdate.devtest;

import fr.frostbreker.frostbackport.gameevent.GameEventDispatcher;
import fr.frostbreker.frostbackport.gameevent.WildGameEvents;
import fr.frostbreker.wildupdate.block.SculkSensorBlock;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.block.SculkShriekerTileEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogVariant;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModEffects;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModWorldGen;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import fr.frostbreker.wildupdate.world.biome.ModBiomes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.monster.ZombieEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.potion.PotionUtils;
import net.minecraft.potion.Potions;
import net.minecraft.tileentity.LockableLootTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.datafix.codec.DatapackCodec;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.settings.DimensionGeneratorSettings;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistryEntry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Dev-only smoke test (source set devtest, run with -Pautoworld): creates a new world, audits the registries, shows
 * the mobs, runs the sculk checks and visits the Mangrove Swamp, the Deep Dark zone and the Ancient City. Results go
 * to the log with the prefix "DEVTEST"; screenshots to run/screenshots/devtest-wu-N-label.png.
 */
@Mod.EventBusSubscriber(modid = "wildupdate", value = Dist.CLIENT)
public final class AutoWorld {
    private static final Logger LOG = LogManager.getLogger();
    private static final String NS = "wildupdate";
    private static final Deque<Runnable> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static boolean planned;
    private static int wait;
    private static int shot;

    private AutoWorld() {
    }

    @SubscribeEvent
    public static void onScreen(GuiScreenEvent.InitGuiEvent.Post event) {
        if (started || !(event.getGui() instanceof MainMenuScreen) || !Boolean.getBoolean("wildupdate.devtest.autoworld")) {
            return;
        }
        started = true;
        Minecraft mc = Minecraft.getInstance();
        String name = "devtest-" + System.currentTimeMillis();
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        WorldSettings settings = new WorldSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, rules,
                DatapackCodec.DEFAULT);
        DynamicRegistries.Impl access = DynamicRegistries.builtin();
        LOG.info("DEVTEST creating world {}", name);
        mc.createLevel(name, settings, access, DimensionGeneratorSettings.makeDefault(
                access.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY), access.registryOrThrow(Registry.BIOME_REGISTRY),
                access.registryOrThrow(Registry.NOISE_GENERATOR_SETTINGS_REGISTRY)));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !started) {
            return;
        }
        List<ServerPlayerEntity> players = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayerEntity player = players.get(0);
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

    private static void plan(ServerPlayerEntity player) {
        ServerWorld level = player.getLevel();
        STEPS.add(AutoWorld::audit);
        STEPS.add(() -> {
            // The arena must be loaded before it can be filled.
            player.abilities.flying = true;
            player.onUpdateAbilities();
            player.teleportTo(level, 0.5, 202.5, -6.5, 0, 15);
            wait = 60;
        });
        STEPS.add(() -> showMobs(player, level));
        STEPS.add(() -> screenshot("mobs"));
        STEPS.add(() -> mudCheck(player, level));
        STEPS.add(() -> sensorCheck(player, level));
        STEPS.add(() -> catalystCheck(player, level));
        STEPS.add(() -> shriekerCheck(player, level));
        STEPS.add(() -> mangrove(player, level));
        STEPS.add(() -> deepDark(player, level));
        STEPS.add(() -> ancientCity(player, level));
    }

    private static boolean ours(IForgeRegistryEntry<?> e) {
        return e.getRegistryName() != null && NS.equals(e.getRegistryName().getNamespace());
    }

    // --- registries -------------------------------------------------------------------------------------------

    private static void audit() {
        Minecraft mc = Minecraft.getInstance();
        IBakedModel missing = mc.getModelManager().getMissingModel();
        List<String> noLang = new ArrayList<>();
        List<String> noModel = new ArrayList<>();
        int blocks = 0;
        int items = 0;
        int entities = 0;
        for (Block b : ForgeRegistries.BLOCKS.getValues()) {
            if (!ours(b)) {
                continue;
            }
            blocks++;
            for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                if (s.getRenderShape() == BlockRenderType.MODEL
                        && mc.getBlockRenderer().getBlockModelShaper().getBlockModel(s) == missing) {
                    noModel.add(s.toString());
                    break;
                }
            }
        }
        for (net.minecraft.item.Item item : ForgeRegistries.ITEMS.getValues()) {
            if (!ours(item)) {
                continue;
            }
            items++;
            ItemStack stack = new ItemStack(item);
            if (!I18n.exists(stack.getDescriptionId())) {
                noLang.add(stack.getDescriptionId());
            }
            if (mc.getItemRenderer().getModel(stack, null, null) == missing) {
                noModel.add("item " + item.getRegistryName());
            }
        }
        for (EntityType<?> t : ForgeRegistries.ENTITIES.getValues()) {
            if (ours(t)) {
                entities++;
                Entity probe = mc.level == null ? null : t.create(mc.level);
                Object renderer = probe == null ? null : mc.getEntityRenderDispatcher().getRenderer(probe);
                LOG.info("DEVTEST renderer {} -> {}", t.getRegistryName(), renderer == null ? "MISSING" : renderer.getClass().getSimpleName());
                if (!I18n.exists(t.getDescriptionId())) {
                    noLang.add(t.getDescriptionId());
                }
            }
        }
        for (net.minecraft.potion.Effect e : ForgeRegistries.POTIONS.getValues()) {
            if (ours(e) && !I18n.exists(e.getDescriptionId())) {
                noLang.add(e.getDescriptionId());
            }
        }
        for (net.minecraft.enchantment.Enchantment e : ForgeRegistries.ENCHANTMENTS.getValues()) {
            if (ours(e) && !I18n.exists(e.getDescriptionId())) {
                noLang.add(e.getDescriptionId());
            }
        }
        for (Biome e : ForgeRegistries.BIOMES.getValues()) {
            ResourceLocation id = e.getRegistryName();
            if (ours(e) && !I18n.exists("biome." + id.getNamespace() + "." + id.getPath())) {
                noLang.add("biome." + id);
            }
        }
        LOG.info("DEVTEST registry blocks={} items={} entities={}", blocks, items, entities);
        LOG.info("DEVTEST missing lang ({}): {}", noLang.size(), noLang);
        LOG.info("DEVTEST missing model ({}): {}", noModel.size(), noModel);
    }

    // --- showcase ---------------------------------------------------------------------------------------------

    private static void arena(ServerPlayerEntity player, ServerWorld level) {
        List<Entity> all = new ArrayList<>();
        level.getAllEntities().forEach(all::add);
        for (Entity e : all) {
            if (e != null && !(e instanceof ServerPlayerEntity)) {
                e.remove();
            }
        }
        run(player, "fill -20 199 -20 20 199 20 minecraft:grass_block");
        run(player, "fill -20 200 -20 20 215 20 minecraft:air");
        run(player, "time set noon");
    }

    private static void showMobs(ServerPlayerEntity player, ServerWorld level) {
        arena(player, level);
        spawn(level, ModEntities.WARDEN.get(), -6, 200, 4, null);
        spawn(level, ModEntities.ALLAY.get(), -2, 201, 2, null);
        spawn(level, ModEntities.FROG.get(), 0, 200, 2, FrogVariant.TEMPERATE);
        spawn(level, ModEntities.FROG.get(), 1.5, 200, 2, FrogVariant.WARM);
        spawn(level, ModEntities.FROG.get(), 3, 200, 2, FrogVariant.COLD);
        level.setBlock(new BlockPos(5, 199, 2), Blocks.WATER.defaultBlockState(), 3);
        spawn(level, ModEntities.TADPOLE.get(), 5.5, 199.2, 2.5, null);
        spawn(level, ModEntities.BOAT.get(), -4, 200, -1, null);
        spawn(level, ModEntities.CHEST_BOAT.get(), 3, 200, -1, null);
        player.teleportTo(level, 0.5, 202.5, -6.5, 0, 15);
        wait = 60;
    }

    private static void spawn(ServerWorld level, EntityType<?> type, double x, double y, double z, FrogVariant variant) {
        Entity e = type.create(level);
        if (e == null) {
            LOG.info("DEVTEST spawn {} FAILED", type.getRegistryName());
            return;
        }
        e.moveTo(x, y, z, 180, 0);
        if (e instanceof MobEntity) {
            MobEntity mob = (MobEntity) e;
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), SpawnReason.COMMAND, null, null);
            mob.setNoAi(true);
        }
        if (e instanceof FrogEntity && variant != null) {
            ((FrogEntity) e).setVariant(variant);
        }
        level.addFreshEntity(e);
    }

    // --- functional checks ------------------------------------------------------------------------------------

    private static void mudCheck(ServerPlayerEntity player, ServerWorld level) {
        arena(player, level);
        BlockPos dirt = new BlockPos(0, 200, 0);
        level.setBlock(dirt, Blocks.DIRT.defaultBlockState(), 3);
        ItemStack bottle = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
        player.setItemInHand(Hand.MAIN_HAND, bottle);
        player.gameMode.useItemOn(player, level, bottle, Hand.MAIN_HAND,
                new BlockRayTraceResult(Vector3d.atCenterOf(dirt).add(0, 0.5, 0), Direction.UP, dirt, false));
        check("water bottle turns dirt into mud", level.getBlockState(dirt).is(ModBlocks.MUD.get()));
        player.setItemInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static int power(ServerWorld level, BlockPos sensor) {
        return level.getBlockState(sensor).getValue(SculkSensorBlock.POWER);
    }

    private static void sensorCheck(ServerPlayerEntity player, ServerWorld level) {
        arena(player, level);
        BlockPos sensor = new BlockPos(0, 200, 0);
        level.setBlock(sensor, ModBlocks.SCULK_SENSOR.get().defaultBlockState(), 3);
        player.teleportTo(level, 0.5, 200, -15.5, 0, 0);
        STEPS.addFirst(() -> {
            BlockPos far = new BlockPos(0, 200, 8);
            level.setBlock(far, Blocks.STONE.defaultBlockState(), 3);
            GameEventDispatcher.post(level, WildGameEvents.BLOCK_PLACE, far, player, Blocks.STONE.defaultBlockState());
            STEPS.addFirst(() -> {
                LOG.info("DEVTEST sensor power at 8 blocks = {} (1.19: 1)", power(level, sensor));
                check("sculk sensor hears a block placed 8 blocks away", power(level, sensor) > 0);
                wait = 60;
                STEPS.addFirst(() -> {
                    BlockPos near = new BlockPos(1, 200, 0);
                    level.setBlock(near, Blocks.STONE.defaultBlockState(), 3);
                    GameEventDispatcher.post(level, WildGameEvents.BLOCK_PLACE, near, player, Blocks.STONE.defaultBlockState());
                    STEPS.addFirst(() -> {
                        LOG.info("DEVTEST sensor power at 1 block = {} (1.19: 14)", power(level, sensor));
                        check("sculk sensor power at 1 block", power(level, sensor) >= 13);
                        wait = 60;
                        STEPS.addFirst(() -> {
                            BlockPos wool = new BlockPos(0, 200, 4);
                            level.setBlock(wool, Blocks.WHITE_WOOL.defaultBlockState(), 3);
                            GameEventDispatcher.post(level, WildGameEvents.BLOCK_PLACE, wool, player, Blocks.WHITE_WOOL.defaultBlockState());
                            STEPS.addFirst(() -> check("placing wool is not heard", power(level, sensor) == 0));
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

    private static void catalystCheck(ServerPlayerEntity player, ServerWorld level) {
        arena(player, level);
        run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
        BlockPos cat = new BlockPos(0, 200, 0);
        level.setBlock(cat, ModBlocks.SCULK_CATALYST.get().defaultBlockState(), 3);
        ZombieEntity zombie = EntityType.ZOMBIE.create(level);
        zombie.moveTo(3.5, 200, 0.5, 0, 0);
        zombie.setNoAi(true);
        level.addFreshEntity(zombie);
        player.teleportTo(level, 0.5, 206, -8.5, 0, 40);
        STEPS.addFirst(() -> {
            zombie.hurt(DamageSource.playerAttack(player), 1000);
            wait = 80;
            STEPS.addFirst(() -> {
                int sculk = 0;
                for (BlockPos p : BlockPos.betweenClosed(-10, 195, -10, 10, 205, 10)) {
                    if (level.getBlockState(p).is(ModBlocks.SCULK.get())) {
                        sculk++;
                    }
                }
                int orbs = level.getEntitiesOfClass(ExperienceOrbEntity.class, new AxisAlignedBB(-10, 195, -10, 10, 210, 10)).size();
                LOG.info("DEVTEST catalyst: sculk blocks={} xp orbs={}", sculk, orbs);
                check("catalyst spreads sculk after a kill", sculk > 0);
                check("catalyst eats the xp orbs", orbs == 0);
                screenshot("catalyst");
                run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
                ZombieEntity second = EntityType.ZOMBIE.create(level);
                second.moveTo(3.5, 200, 0.5, 0, 0);
                second.setNoAi(true);
                level.addFreshEntity(second);
                second.hurt(DamageSource.GENERIC, 1000);
                wait = 60;
                STEPS.addFirst(() -> {
                    boolean spread = false;
                    for (BlockPos p : BlockPos.betweenClosed(-10, 198, -10, 10, 200, 10)) {
                        spread |= level.getBlockState(p).is(ModBlocks.SCULK.get());
                    }
                    check("catalyst spreads after a death without a player", spread);
                });
            });
        });
        wait = 20;
    }

    private static void shriekerCheck(ServerPlayerEntity player, ServerWorld level) {
        arena(player, level);
        run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
        BlockPos pos = new BlockPos(0, 200, 0);
        level.setBlock(pos, ModBlocks.SCULK_SHRIEKER.get().defaultBlockState().setValue(SculkShriekerBlock.CAN_SUMMON, true), 3);
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, 0.5, 200, -6.5, 0, 0);
        WardenSpawnTracker.reset(player);
        WardenSpawnTracker.setWarningLevel(player, 3);
        STEPS.addFirst(() -> {
            TileEntity te = level.getBlockEntity(pos);
            if (te instanceof SculkShriekerTileEntity) {
                ((SculkShriekerTileEntity) te).tryShriek(level, player);
            }
            check("world shrieker shrieks", level.getBlockState(pos).getValue(SculkShriekerBlock.SHRIEKING));
            LOG.info("DEVTEST warning level after shriek = {}", WardenSpawnTracker.getWarningLevel(player));
            wait = 220;
            STEPS.addFirst(() -> {
                int wardens = level.getEntities(ModEntities.WARDEN.get(), e -> true).size();
                check("4th warning summons a warden", wardens > 0);
                check("player gets darkness", player.hasEffect(ModEffects.DARKNESS.get()));
                player.teleportTo(level, 0.5, 202, -10.5, 0, 10);
                STEPS.addFirst(() -> {
                    screenshot("warden-summoned");
                    player.setGameMode(GameType.CREATIVE);
                    player.removeAllEffects();
                });
                wait = 20;
            });
        });
        wait = 5;
    }

    // --- world ------------------------------------------------------------------------------------------------

    private static void spectate(ServerPlayerEntity player) {
        player.setGameMode(GameType.SPECTATOR);
        player.addEffect(new EffectInstance(Effects.NIGHT_VISION, 99999, 0, false, false));
    }

    private static void mangrove(ServerPlayerEntity player, ServerWorld level) {
        Biome biome = level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY).get(ModBiomes.MANGROVE_SWAMP_KEY);
        BlockPos p = biome == null ? null : level.findNearestBiome(biome, new BlockPos(0, 64, 0), 6400, 8);
        LOG.info("DEVTEST biome mangrove_swamp at {}", p == null ? "NOT FOUND" : p);
        if (p == null) {
            return;
        }
        spectate(player);
        player.teleportTo(level, p.getX() + 0.5, 100, p.getZ() + 0.5, 0, 40);
        wait = 160;
        STEPS.addFirst(() -> {
            BlockPos at = player.blockPosition();
            int top = level.getHeight(Heightmap.Type.MOTION_BLOCKING, at.getX(), at.getZ());
            LOG.info("DEVTEST biome at feet: {}", level.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY)
                    .getKey(level.getBiome(new BlockPos(at.getX(), top, at.getZ()))));
            int floor = level.getHeight(Heightmap.Type.OCEAN_FLOOR, at.getX(), at.getZ());
            LOG.info("DEVTEST mod blocks near mangrove ground {}: {}", floor, count(level, new BlockPos(at.getX(), floor, at.getZ()), 40, 12));
            int tallest = 0;
            for (int dx = -40; dx <= 40; dx += 2) {
                for (int dz = -40; dz <= 40; dz += 2) {
                    tallest = Math.max(tallest, level.getHeight(Heightmap.Type.MOTION_BLOCKING, at.getX() + dx, at.getZ() + dz)
                            - level.getHeight(Heightmap.Type.OCEAN_FLOOR, at.getX() + dx, at.getZ() + dz));
                }
            }
            LOG.info("DEVTEST mangrove tallest canopy above ground = {} (1.19: about 20 at most)", tallest);
            check("mangrove trees are not stacked", tallest <= 26);
            player.teleportTo(level, at.getX() + 0.5, top + 25, at.getZ() - 20.5, 0, 40);
            wait = 100;
            STEPS.addFirst(() -> screenshot("mangrove_swamp"));
        });
    }

    private static void deepDark(ServerPlayerEntity player, ServerWorld level) {
        long seed = level.getSeed();
        BlockPos found = null;
        for (int r = 0; r < 4000 && found == null; r += 64) {
            for (int x = -r; x <= r && found == null; x += 64) {
                for (int z = -r; z <= r; z += 64) {
                    if ((Math.abs(x) == r || Math.abs(z) == r) && DeepDarkZone.isDeepDarkColumn(seed, x, z)
                            && DeepDarkZone.isDeepDarkColumn(seed, x + 32, z + 32) && DeepDarkZone.isDeepDarkColumn(seed, x - 32, z - 32)) {
                        found = new BlockPos(x, 10, z);
                        break;
                    }
                }
            }
        }
        LOG.info("DEVTEST deep dark zone at {}", found == null ? "NOT FOUND" : found);
        if (found == null) {
            return;
        }
        spectate(player);
        BlockPos p = found;
        player.teleportTo(level, p.getX() + 0.5, 10, p.getZ() + 0.5, 0, 20);
        wait = 160;
        STEPS.addFirst(() -> {
            LOG.info("DEVTEST mod blocks in deep dark near {}: {}", p, count(level, p, 40, 10));
            wait = 20;
            STEPS.addFirst(() -> screenshot("deep_dark"));
        });
    }

    private static void ancientCity(ServerPlayerEntity player, ServerWorld level) {
        BlockPos p = level.findNearestMapFeature(ModWorldGen.ANCIENT_CITY.get(), player.blockPosition(), 100, false);
        LOG.info("DEVTEST ancient city at {}", p == null ? "NOT FOUND" : p);
        if (p == null) {
            return;
        }
        spectate(player);
        player.teleportTo(level, p.getX() + 0.5, 30, p.getZ() + 0.5, 0, 50);
        wait = 200;
        STEPS.addFirst(() -> {
            BlockPos at = player.blockPosition();
            Map<String, Integer> counts = count(level, at, 64, 30);
            LOG.info("DEVTEST ancient city blocks near {}: {}", at, counts);
            int summon = 0;
            int shriekers = 0;
            int chests = 0;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-64, -30, -64), at.offset(64, 30, 64))) {
                if (!level.isLoaded(q)) {
                    continue;
                }
                BlockState s = level.getBlockState(q);
                if (s.is(ModBlocks.SCULK_SHRIEKER.get())) {
                    shriekers++;
                    if (s.getValue(SculkShriekerBlock.CAN_SUMMON)) {
                        summon++;
                    }
                } else if (s.is(Blocks.CHEST) && level.getBlockEntity(q) instanceof LockableLootTileEntity) {
                    chests++;
                    LOG.info("DEVTEST chest {} loot={}", q.immutable(),
                            level.getBlockEntity(q).save(new net.minecraft.nbt.CompoundNBT()).getString("LootTable"));
                }
            }
            LOG.info("DEVTEST ancient city shriekers={} can_summon={} chests={}", shriekers, summon, chests);
            check("ancient city found with blocks", counts.getOrDefault("wildupdate:reinforced_deepslate", 0) > 0);
            wait = 20;
            STEPS.addFirst(() -> screenshot("ancient_city"));
        });
    }

    private static Map<String, Integer> count(ServerWorld level, BlockPos c, int r, int h) {
        Map<String, Integer> counts = new TreeMap<>();
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -h, -r), c.offset(r, h, r))) {
            if (!level.isLoaded(q)) {
                continue;
            }
            ResourceLocation n = level.getBlockState(q).getBlock().getRegistryName();
            if (n != null && NS.equals(n.getNamespace())) {
                counts.merge(n.toString(), 1, Integer::sum);
            }
        }
        return counts;
    }

    // --- helpers ----------------------------------------------------------------------------------------------

    private static void screenshot(String label) {
        int n = ++shot;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
        });
        // two rendered frames later
        STEPS.addFirst(() -> mc.execute(() -> {
            ScreenShotHelper.grab(mc.gameDirectory, "devtest-wu-" + n + "-" + label + ".png", mc.getWindow().getWidth(),
                    mc.getWindow().getHeight(), mc.getMainRenderTarget(), msg -> LOG.info("DEVTEST screenshot {} {}", n, label));
            mc.options.hideGui = false;
        }));
        wait = Math.max(wait, 5);
    }

    private static void check(String name, boolean ok) {
        LOG.info("DEVTEST check {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void run(ServerPlayerEntity player, String command) {
        player.server.getCommands().performCommand(player.createCommandSourceStack().withPermission(4), command);
    }
}

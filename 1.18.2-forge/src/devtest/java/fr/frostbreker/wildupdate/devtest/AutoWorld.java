package fr.frostbreker.wildupdate.devtest;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import fr.frostbreker.wildupdate.block.SculkShriekerBlock;
import fr.frostbreker.wildupdate.block.SculkShriekerBlockEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogVariant;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.init.ModEffects;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.sculk.WardenSpawnTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.feature.ConfiguredStructureFeature;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Dev-only smoke test (source set devtest, run with -Pautoworld): creates a new world, audits the registries, shows
 * the blocks and mobs, runs the sculk checks and visits the biomes and the Ancient City. Results go to the log with
 * the prefix "DEVTEST"; screenshots to run/screenshots/devtest-wu-N.png.
 */
@Mod.EventBusSubscriber(modid = "wildupdate", value = Dist.CLIENT)
public final class AutoWorld {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String NS = "wildupdate";
    private static final Deque<Runnable> STEPS = new ArrayDeque<>();
    private static boolean started;
    private static boolean planned;
    private static int wait;
    private static int shot;

    private AutoWorld() {
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.InitScreenEvent.Post event) {
        if (started || !(event.getScreen() instanceof TitleScreen) || !Boolean.getBoolean("wildupdate.devtest.autoworld")) {
            return;
        }
        started = true;
        Minecraft mc = Minecraft.getInstance();
        String name = "devtest-" + System.currentTimeMillis();
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.NORMAL, true, rules,
                DataPackConfig.DEFAULT);
        RegistryAccess.Writable access = RegistryAccess.builtinCopy();
        LOG.info("DEVTEST creating world {}", name);
        mc.createLevel(name, settings, access, WorldGenSettings.makeDefault(access));
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !started) {
            return;
        }
        List<ServerPlayer> players = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer player = players.get(0);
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

    private static void plan(ServerPlayer player) {
        ServerLevel level = player.getLevel();
        STEPS.add(() -> audit());
        STEPS.add(() -> showBlocks(player, level));
        STEPS.add(() -> screenshot("blocks"));
        STEPS.add(() -> showMobs(player, level));
        STEPS.add(() -> screenshot("mobs"));
        STEPS.add(() -> mudCheck(player, level));
        STEPS.add(() -> sensorCheck(player, level));
        STEPS.add(() -> catalystCheck(player, level));
        STEPS.add(() -> shriekerCheck(player, level));
        biome(player, "deep_dark", -40);
        biome(player, "mangrove_swamp", 70);
        STEPS.add(() -> ancientCity(player, level));
    }

    // --- registries -------------------------------------------------------------------------------------------

    private static void audit() {
        Minecraft mc = Minecraft.getInstance();
        var missingModel = mc.getModelManager().getMissingModel();
        List<String> noLang = new ArrayList<>();
        List<String> noModel = new ArrayList<>();
        int blocks = 0;
        int items = 0;
        int entities = 0;
        for (Block b : ForgeRegistries.BLOCKS.getValues()) {
            if (!NS.equals(b.getRegistryName().getNamespace())) {
                continue;
            }
            blocks++;
            for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                if (mc.getBlockRenderer().getBlockModelShaper().getBlockModel(s) == missingModel
                        && s.getRenderShape() == net.minecraft.world.level.block.RenderShape.MODEL) {
                    noModel.add(s.toString());
                    break;
                }
            }
        }
        for (var item : ForgeRegistries.ITEMS.getValues()) {
            if (!NS.equals(item.getRegistryName().getNamespace())) {
                continue;
            }
            items++;
            ItemStack stack = new ItemStack(item);
            if (!I18n.exists(stack.getDescriptionId())) {
                noLang.add(stack.getDescriptionId());
            }
            if (mc.getItemRenderer().getModel(stack, null, null, 0) == missingModel) {
                noModel.add("item " + item.getRegistryName());
            }
        }
        for (EntityType<?> t : ForgeRegistries.ENTITIES.getValues()) {
            if (NS.equals(t.getRegistryName().getNamespace())) {
                entities++;
                if (!I18n.exists(t.getDescriptionId())) {
                    noLang.add(t.getDescriptionId());
                }
            }
        }
        for (var e : ForgeRegistries.MOB_EFFECTS.getValues()) {
            if (NS.equals(e.getRegistryName().getNamespace()) && !I18n.exists(e.getDescriptionId())) {
                noLang.add(e.getDescriptionId());
            }
        }
        for (var e : ForgeRegistries.ENCHANTMENTS.getValues()) {
            if (NS.equals(e.getRegistryName().getNamespace()) && !I18n.exists(e.getDescriptionId())) {
                noLang.add(e.getDescriptionId());
            }
        }
        for (var e : ForgeRegistries.BIOMES.getValues()) {
            ResourceLocation id = e.getRegistryName();
            if (NS.equals(id.getNamespace()) && !I18n.exists("biome." + id.getNamespace() + "." + id.getPath())) {
                noLang.add("biome." + id);
            }
        }
        LOG.info("DEVTEST registry blocks={} items={} entities={}", blocks, items, entities);
        LOG.info("DEVTEST missing lang ({}): {}", noLang.size(), noLang);
        LOG.info("DEVTEST missing model ({}): {}", noModel.size(), noModel);
    }

    // --- showcase ---------------------------------------------------------------------------------------------

    private static void arena(ServerPlayer player, ServerLevel level) {
        List<Entity> all = new ArrayList<>();
        level.getAllEntities().forEach(all::add);
        for (Entity e : all) {
            if (e != null && !(e instanceof ServerPlayer)) {
                e.discard();
            }
        }
        run(player, "fill -20 199 -20 20 199 20 minecraft:grass_block");
        run(player, "fill -20 200 -20 20 215 20 minecraft:air");
        run(player, "time set noon");
    }

    private static void showBlocks(ServerPlayer player, ServerLevel level) {
        arena(player, level);
        List<Block> list = new ArrayList<>();
        for (Block b : ForgeRegistries.BLOCKS.getValues()) {
            if (NS.equals(b.getRegistryName().getNamespace())) {
                list.add(b);
            }
        }
        int perRow = 12;
        for (int i = 0; i < list.size(); i++) {
            BlockPos pos = new BlockPos(-11 + (i % perRow) * 2, 200, 4 + (i / perRow) * 2);
            Block b = list.get(i);
            BlockState state = b.defaultBlockState();
            String path = b.getRegistryName().getPath();
            if (path.contains("propagule") && !path.startsWith("potted")) {
                level.setBlock(pos, ModBlocks.MUD.get().defaultBlockState(), 3);
                pos = pos.above();
            }
            if (path.contains("wall_sign") || path.equals("frogspawn")) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
                if (path.equals("frogspawn")) {
                    pos = pos.above();
                }
            }
            if (state.canSurvive(level, pos) || !path.contains("wall")) {
                level.setBlock(pos, state, 3);
            }
        }
        LOG.info("DEVTEST placed {} blocks: {}", list.size(), list.stream().map(b -> b.getRegistryName().getPath()).toList());
        player.teleportTo(level, 0.5, 206, -8.5, 0, 35);
        wait = 60;
    }

    private static void showMobs(ServerPlayer player, ServerLevel level) {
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

    private static void spawn(ServerLevel level, EntityType<?> type, double x, double y, double z, FrogVariant variant) {
        Entity e = type.create(level);
        if (e == null) {
            LOG.info("DEVTEST spawn {} FAILED", type.getRegistryName());
            return;
        }
        e.moveTo(x, y, z, 180, 0);
        if (e instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.COMMAND, null, null);
            mob.setNoAi(true);
        }
        if (e instanceof FrogEntity frog && variant != null) {
            frog.setVariant(variant);
        }
        level.addFreshEntity(e);
    }

    // --- functional checks ------------------------------------------------------------------------------------

    private static void mudCheck(ServerPlayer player, ServerLevel level) {
        arena(player, level);
        BlockPos dirt = new BlockPos(0, 200, 0);
        level.setBlock(dirt, Blocks.DIRT.defaultBlockState(), 3);
        ItemStack bottle = PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
        player.setItemInHand(InteractionHand.MAIN_HAND, bottle);
        player.gameMode.useItemOn(player, level, bottle, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(dirt).add(0, 0.5, 0), Direction.UP, dirt, false));
        check("water bottle turns dirt into mud", level.getBlockState(dirt).is(ModBlocks.MUD.get()));
        // mud above a block above pointed dripstone -> clay (random tick based)
        BlockPos mud = new BlockPos(4, 205, 0);
        level.setBlock(mud, ModBlocks.MUD.get().defaultBlockState(), 3);
        level.setBlock(mud.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(mud.below(2), Blocks.POINTED_DRIPSTONE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN), 3);
        BlockState stone = level.getBlockState(mud.below(2));
        for (int i = 0; i < 400 && !level.getBlockState(mud).is(Blocks.CLAY); i++) {
            stone.randomTick(level, mud.below(2), level.random);
        }
        check("mud above pointed dripstone becomes clay", level.getBlockState(mud).is(Blocks.CLAY));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void sensorCheck(ServerPlayer player, ServerLevel level) {
        arena(player, level);
        BlockPos sensor = new BlockPos(0, 200, 0);
        level.setBlock(sensor, Blocks.SCULK_SENSOR.defaultBlockState(), 3);
        player.teleportTo(level, 0.5, 200, -15.5, 0, 0);
        STEPS.addFirst(() -> {
            level.setBlock(new BlockPos(0, 200, 8), Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(new BlockPos(0, 200, 6), Blocks.STONE.defaultBlockState(), 3);
            level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.BLOCK_PLACE, new BlockPos(0, 200, 8));
            STEPS.addFirst(() -> {
                int power = level.getBlockState(sensor).getValue(net.minecraft.world.level.block.SculkSensorBlock.POWER);
                LOG.info("DEVTEST sensor power at 8 blocks = {} (1.19: 1)", power);
                check("sculk sensor hears a block placed 8 blocks away", power > 0);
                wait = 60;
                STEPS.addFirst(() -> {
                    level.setBlock(new BlockPos(1, 200, 0), Blocks.STONE.defaultBlockState(), 3);
                    level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.BLOCK_PLACE, new BlockPos(1, 200, 0));
                    STEPS.addFirst(() -> {
                        int p = level.getBlockState(sensor).getValue(net.minecraft.world.level.block.SculkSensorBlock.POWER);
                        LOG.info("DEVTEST sensor power at 1 block = {} (1.19: 14)", p);
                        check("sculk sensor power at 1 block", p >= 13);
                        // wool on the sensor's path: a block placed on top of wool must be ignored
                        wait = 60;
                        STEPS.addFirst(() -> {
                            level.setBlock(new BlockPos(0, 200, 4), Blocks.WHITE_WOOL.defaultBlockState(), 3);
                            level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.STEP, new BlockPos(0, 201, 4));
                            STEPS.addFirst(() -> {
                                check("step on wool is not heard",
                                        level.getBlockState(sensor).getValue(net.minecraft.world.level.block.SculkSensorBlock.POWER) == 0);
                                level.gameEvent(player, net.minecraft.world.level.gameevent.GameEvent.STEP, new BlockPos(0, 201, 6));
                                STEPS.addFirst(() -> check("step on stone is heard",
                                        level.getBlockState(sensor).getValue(net.minecraft.world.level.block.SculkSensorBlock.POWER) > 0));
                                wait = 15;
                            });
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

    private static void catalystCheck(ServerPlayer player, ServerLevel level) {
        arena(player, level);
        run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
        BlockPos cat = new BlockPos(0, 200, 0);
        level.setBlock(cat, ModBlocks.SCULK_CATALYST.get().defaultBlockState(), 3);
        Zombie zombie = EntityType.ZOMBIE.create(level);
        zombie.moveTo(3.5, 200, 0.5, 0, 0);
        zombie.setNoAi(true);
        level.addFreshEntity(zombie);
        player.teleportTo(level, 0.5, 206, -8.5, 0, 40);
        STEPS.addFirst(() -> {
            zombie.hurt(net.minecraft.world.damagesource.DamageSource.playerAttack(player), 1000);
            wait = 80;
            STEPS.addFirst(() -> {
                int sculk = 0;
                for (BlockPos p : BlockPos.betweenClosed(-10, 195, -10, 10, 205, 10)) {
                    if (level.getBlockState(p).is(ModBlocks.SCULK.get())) {
                        sculk++;
                    }
                }
                long orbs = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class,
                        new net.minecraft.world.phys.AABB(-10, 195, -10, 10, 210, 10)).size();
                LOG.info("DEVTEST catalyst: sculk blocks={} xp orbs={}", sculk, orbs);
                check("catalyst spreads sculk after a kill", sculk > 0);
                check("catalyst eats the xp orbs", orbs == 0);
                screenshot("catalyst");
                run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
                Zombie second = EntityType.ZOMBIE.create(level);
                second.moveTo(3.5, 200, 0.5, 0, 0);
                second.setNoAi(true);
                level.addFreshEntity(second);
                second.hurt(net.minecraft.world.damagesource.DamageSource.GENERIC, 1000);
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

    private static void shriekerCheck(ServerPlayer player, ServerLevel level) {
        arena(player, level);
        run(player, "fill -10 199 -10 10 199 10 minecraft:stone");
        BlockPos pos = new BlockPos(0, 200, 0);
        level.setBlock(pos, ModBlocks.SCULK_SHRIEKER.get().defaultBlockState().setValue(SculkShriekerBlock.CAN_SUMMON, true), 3);
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, 0.5, 200, -6.5, 0, 0);
        WardenSpawnTracker.reset(player);
        WardenSpawnTracker.setWarningLevel(player, 3);
        STEPS.addFirst(() -> {
            if (level.getBlockEntity(pos) instanceof SculkShriekerBlockEntity be) {
                be.tryShriek(level, player);
            }
            boolean shrieking = level.getBlockState(pos).getValue(SculkShriekerBlock.SHRIEKING);
            check("world shrieker shrieks", shrieking);
            LOG.info("DEVTEST warning level after shriek = {}", WardenSpawnTracker.getWarningLevel(player));
            wait = 220;
            STEPS.addFirst(() -> {
                long wardens = level.getEntities(ModEntities.WARDEN.get(), e -> true).size();
                boolean dark = player.hasEffect(ModEffects.DARKNESS.get());
                check("4th warning summons a warden", wardens > 0);
                check("player gets darkness", dark);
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

    private static void biome(ServerPlayer player, String path, int y) {
        STEPS.add(() -> {
            ServerLevel level = player.getLevel();
            ResourceLocation id = new ResourceLocation(NS, path);
            Pair<BlockPos, Holder<Biome>> found = level.findNearestBiome(h -> h.is(id), new BlockPos(0, y, 0), 6400, 32);
            LOG.info("DEVTEST biome {} at {}", id, found == null ? "NOT FOUND" : found.getFirst());
            if (found == null) {
                return;
            }
            BlockPos p = found.getFirst();
            player.setGameMode(GameType.SPECTATOR);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 99999, 0, false, false));
            player.teleportTo(level, p.getX() + 0.5, y, p.getZ() + 0.5, 0, 20);
            wait = 160;
            STEPS.addFirst(() -> {
                BlockPos at = player.blockPosition();
                LOG.info("DEVTEST biome at feet: {}", level.getBiome(at).unwrapKey().map(k -> k.location().toString()).orElse("?"));
                LOG.info("DEVTEST mod blocks near {}: {}", at, count(level, at, 40, 40));
                if (path.equals("mangrove_swamp")) {
                    int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
                    player.teleportTo(level, at.getX() + 0.5, top + 25, at.getZ() - 20.5, 0, 40);
                    wait = 100;
                } else {
                    wait = 20;
                }
                STEPS.addFirst(() -> screenshot(path));
            });
        });
    }

    private static void ancientCity(ServerPlayer player, ServerLevel level) {
        Registry<ConfiguredStructureFeature<?, ?>> reg = level.registryAccess().registryOrThrow(Registry.CONFIGURED_STRUCTURE_FEATURE_REGISTRY);
        List<Holder<ConfiguredStructureFeature<?, ?>>> holders = new ArrayList<>();
        reg.holders().filter(h -> h.unwrapKey().map(k -> k.location().getNamespace().equals(NS)).orElse(false)).forEach(holders::add);
        LOG.info("DEVTEST mod structures: {}", holders.stream().map(h -> h.unwrapKey().map(k -> k.location().toString()).orElse("?")).toList());
        if (holders.isEmpty()) {
            return;
        }
        Pair<BlockPos, Holder<ConfiguredStructureFeature<?, ?>>> found = level.getChunkSource().getGenerator()
                .findNearestMapFeature(level, HolderSet.direct(holders), player.blockPosition(), 100, false);
        LOG.info("DEVTEST ancient city at {}", found == null ? "NOT FOUND" : found.getFirst());
        if (found == null) {
            return;
        }
        BlockPos p = found.getFirst();
        player.setGameMode(GameType.SPECTATOR);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 99999, 0, false, false));
        player.teleportTo(level, p.getX() + 0.5, -20, p.getZ() + 0.5, 0, 50);
        wait = 200;
        STEPS.addFirst(() -> {
            BlockPos at = player.blockPosition();
            Map<String, Integer> counts = count(level, at, 64, 40);
            LOG.info("DEVTEST ancient city blocks near {}: {}", at, counts);
            int summon = 0;
            int shriekers = 0;
            int chests = 0;
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-64, -40, -64), at.offset(64, 40, 64))) {
                if (!level.isLoaded(q)) {
                    continue;
                }
                BlockState s = level.getBlockState(q);
                if (s.is(ModBlocks.SCULK_SHRIEKER.get())) {
                    shriekers++;
                    if (s.getValue(SculkShriekerBlock.CAN_SUMMON)) {
                        summon++;
                    }
                } else if (s.is(Blocks.CHEST) && level.getBlockEntity(q) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c) {
                    chests++;
                    CompoundTagHolder.log(c);
                }
            }
            LOG.info("DEVTEST ancient city shriekers={} can_summon={} chests={}", shriekers, summon, chests);
            check("ancient city found with blocks", counts.getOrDefault("wildupdate:reinforced_deepslate", 0) > 0
                    || counts.getOrDefault("wildupdate:sculk", 0) > 0);
            wait = 20;
            STEPS.addFirst(() -> screenshot("ancient_city"));
        });
    }

    /** Logs the loot table a chest will roll. */
    private static final class CompoundTagHolder {
        static void log(net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c) {
            var tag = c.saveWithoutMetadata();
            LOG.info("DEVTEST chest {} loot={}", c.getBlockPos(), tag.getString("LootTable"));
        }
    }

    private static Map<String, Integer> count(ServerLevel level, BlockPos c, int r, int h) {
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
            mc.execute(() -> mc.execute(() -> {
                Screenshot.grab(mc.gameDirectory, "devtest-wu-" + n + "-" + label + ".png", mc.getMainRenderTarget(),
                        msg -> LOG.info("DEVTEST screenshot {} {}", n, label));
                mc.options.hideGui = false;
            }));
        });
    }

    private static void check(String name, boolean ok) {
        LOG.info("DEVTEST check {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void run(ServerPlayer player, String command) {
        player.server.getCommands().performCommand(player.createCommandSourceStack().withPermission(4)
                .withCallback((ctx, ok, result) -> {
                    if (!ok) {
                        LOG.info("DEVTEST command failed: /{}", command);
                    }
                }), command);
    }

    @SuppressWarnings("unused")
    private static File dir() {
        return Minecraft.getInstance().gameDirectory;
    }
}

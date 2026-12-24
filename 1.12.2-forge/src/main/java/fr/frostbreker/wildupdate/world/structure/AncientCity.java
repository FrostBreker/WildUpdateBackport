package fr.frostbreker.wildupdate.world.structure;

import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraft.world.storage.loot.functions.SetCount;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.item.Item;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.block.BlockFalling;
import net.minecraft.command.CommandLocate;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The 1.19 Ancient City at the bottom of a 1.12.2 world: its parts may lie up to 116 blocks away from the centre. */
@Mod.EventBusSubscriber(modid = WildUpdateMod.MOD_ID)
public final class AncientCity {
    /** The height of the streets. */
    private static final int GROUND = 10;
    private static final int MAX_DEPTH = 7;
    /** The number of chunks between the start of a city and the farthest terrain that it changes. */
    private static final int REACH = 9;
    private static final int RADIUS = 112;
    private static final StructureGrid GRID = new StructureGrid(24, 8, 20083232);

    private static JigsawPools pools;
    private static World layoutWorld;
    private static final Map<ChunkPos, List<PlacedPiece>> LAYOUTS = new LinkedHashMap<ChunkPos, List<PlacedPiece>>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ChunkPos, List<PlacedPiece>> eldest) {
            return this.size() > 16;
        }
    };

    private AncientCity() {
    }

    private static boolean enabled() {
        return BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ANCIENT_CITY)
                && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_DEEP_DARK);
    }

    private static boolean isCity(World world, ChunkPos chunk) {
        int x = chunk.getXStart() + 8;
        int z = chunk.getZStart() + 8;
        return DeepDarkZone.isDeepDarkColumn(world.getSeed(), x, z) && !DeepDarkZone.isOcean(world, x, z);
    }

    private static Set<ChunkPos> citiesAround(World world, int chunkX, int chunkZ) {
        Set<ChunkPos> found = new LinkedHashSet<>();
        if (!enabled()) {
            return found;
        }
        for (int dx = -REACH; dx <= REACH; dx += REACH) {
            for (int dz = -REACH; dz <= REACH; dz += REACH) {
                ChunkPos chunk = GRID.candidate(world.getSeed(), chunkX + dx, chunkZ + dz);
                if (Math.abs(chunk.x - chunkX) <= REACH && Math.abs(chunk.z - chunkZ) <= REACH && isCity(world, chunk)) {
                    found.add(chunk);
                }
            }
        }
        return found;
    }

    /** The surroundings of a city belong to the Deep Dark too, whatever is around. */
    public static boolean isNear(World world, int x, int z) {
        for (ChunkPos city : citiesAround(world, x >> 4, z >> 4)) {
            int dx = x - city.getXStart() - 8;
            int dz = z - city.getZStart() - 8;
            if (dx * dx + dz * dz <= RADIUS * RADIUS) {
                return true;
            }
        }
        return false;
    }

    private static List<PlacedPiece> layout(World world, ChunkPos chunk) {
        if (layoutWorld != world) {
            LAYOUTS.clear();
            layoutWorld = world;
        }
        return LAYOUTS.computeIfAbsent(chunk, key -> {
            if (pools == null) {
                pools = new JigsawPools("ancient_city_pools.json");
            }
            return JigsawBuilder.build(pools, "ancient_city/city_center", key.getXStart() + 7, GROUND - 1, key.getZStart() + 7, MAX_DEPTH,
                    StructureGrid.random(world.getSeed(), key.x, key.z));
        });
    }

    /** Builds the parts of the cities that lie in the area that this chunk populates. */
    public static void generate(World world, int chunkX, int chunkZ) {
        int x = chunkX * 16 + 8;
        int z = chunkZ * 16 + 8;
        StructureBoundingBox area = new StructureBoundingBox(x, 0, z, x + 15, 255, z + 15);
        boolean instantly = BlockFalling.fallInstantly;
        BlockFalling.fallInstantly = true;
        for (ChunkPos chunk : citiesAround(world, chunkX, chunkZ)) {
            List<PlacedPiece> pieces = layout(world, chunk);
            AncientCityTerrain terrain = AncientCityTerrain.of(pieces, area, GROUND);
            if (terrain != null) {
                terrain.shape(world, area);
                for (PlacedPiece piece : pieces) {
                    piece.place(world, area);
                }
            }
        }
        BlockFalling.fallInstantly = instantly;
    }

    public static BlockPos nearest(World world, BlockPos from) {
        return enabled() && world.provider.getDimension() == 0 ? GRID.nearest(world, from, chunk -> isCity(world, chunk)) : null;
    }

    /** The soul torches of the chests need Nether Update. */
    @SubscribeEvent
    public static void onLootTable(LootTableLoadEvent event) {
        Item torch = Item.getByNameOrId("netherite:soul_torch");
        if (torch != null && event.getName().equals(WildUpdateMod.id("chests/ancient_city"))) {
            LootFunction[] count = {new SetCount(new LootCondition[0], new RandomValueRange(1.0F, 15.0F))};
            event.getTable().getPool("main").addEntry(new LootEntryItem(torch, 5, 0, count, new LootCondition[0], "netherite:soul_torch"));
        }
    }

    /** Adds the city to {@code /locate}. */
    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        if (!(event.getCommand() instanceof CommandLocate) || event.getParameters().length != 1
                || !event.getParameters()[0].equalsIgnoreCase("ancient_city")) {
            return;
        }
        event.setCanceled(true);
        ICommandSender sender = event.getSender();
        BlockPos found = nearest(sender.getEntityWorld(), sender.getPosition());
        TextComponentTranslation message = found == null ? new TextComponentTranslation("commands.locate.failure", "ancient_city")
                : new TextComponentTranslation("commands.locate.success", "ancient_city", found.getX(), found.getZ());
        if (found == null) {
            message.getStyle().setColor(TextFormatting.RED);
        }
        sender.sendMessage(message);
    }
}

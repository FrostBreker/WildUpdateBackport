package fr.frostbreker.wildupdate.event;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.loot.SetInstrumentLootFunction;
import fr.frostbreker.wildupdate.network.LastDeathLocationPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;

public class WildPlayerEvents {
    private static final String TAG_LAST_DEATH = "WildLastDeathLocation";
    private static final String TAG_DIM = "dimension";
    private static final String TAG_POS = "pos";

    private static final ResourceLocation PILLAGER_OUTPOST_CHEST = new ResourceLocation("minecraft", "chests/pillager_outpost");
    private static final ResourceLocation SPAWN_BONUS_CHEST = new ResourceLocation("minecraft", "chests/spawn_bonus_chest");

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GlobalPos deathPos = GlobalPos.of(player.level.dimension(), player.blockPosition());
            saveLastDeathLocation(player, deathPos);
            WildNetwork.sendToPlayer(player, new LastDeathLocationPacket(deathPos));
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        GlobalPos oldDeath = loadLastDeathLocation(event.getOriginal());
        if (oldDeath != null) {
            saveLastDeathLocation(event.getPlayer(), oldDeath);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            WildNetwork.sendToPlayer(player, new LastDeathLocationPacket(loadLastDeathLocation(player)));
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            WildNetwork.sendToPlayer(player, new LastDeathLocationPacket(loadLastDeathLocation(player)));
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            WildNetwork.sendToPlayer(player, new LastDeathLocationPacket(loadLastDeathLocation(player)));
        }
    }

    @SubscribeEvent
    public void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        if (PILLAGER_OUTPOST_CHEST.equals(name)) {
            LootPool hornPool = LootPool.lootPool()
                    .name("wildupdate_goat_horn")
                    .setRolls(UniformGenerator.between(0.0F, 1.0F))
                    .add(LootItem.lootTableItem(ModItems.GOAT_HORN.get())
                            .apply(SetInstrumentLootFunction.setInstrumentOptions("#minecraft:regular_goat_horns")))
                    .build();
            event.getTable().addPool(hornPool);
        } else if (SPAWN_BONUS_CHEST.equals(name) && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_MANGROVE_SWAMP)) {
            LootPool mangrovePool = LootPool.lootPool()
                    .name("wildupdate_bonus_mangrove_log")
                    .setRolls(UniformGenerator.between(0.0F, 1.0F))
                    .add(LootItem.lootTableItem(ModItems.MANGROVE_LOG.get())
                            .setWeight(3)
                            .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                    .build();
            event.getTable().addPool(mangrovePool);
        }
    }

    public static void saveLastDeathLocation(Player player, GlobalPos pos) {
        CompoundTag persisted = player.getPersistentData();
        CompoundTag deathTag = new CompoundTag();
        deathTag.putString(TAG_DIM, pos.dimension().location().toString());
        deathTag.putIntArray(TAG_POS, new int[]{pos.pos().getX(), pos.pos().getY(), pos.pos().getZ()});
        persisted.put(TAG_LAST_DEATH, deathTag);
    }

    @Nullable
    public static GlobalPos loadLastDeathLocation(Player player) {
        CompoundTag persisted = player.getPersistentData();
        if (!persisted.contains(TAG_LAST_DEATH, 10)) {
            return null;
        }
        CompoundTag deathTag = persisted.getCompound(TAG_LAST_DEATH);
        if (!deathTag.contains(TAG_DIM, 8) || !deathTag.contains(TAG_POS, 11)) {
            return null;
        }
        int[] coords = deathTag.getIntArray(TAG_POS);
        if (coords.length < 3) {
            return null;
        }
        ResourceKey<Level> dim = ResourceKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(deathTag.getString(TAG_DIM)));
        return GlobalPos.of(dim, new BlockPos(coords[0], coords[1], coords[2]));
    }
}

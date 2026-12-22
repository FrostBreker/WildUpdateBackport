package fr.frostbreker.wildupdate.event;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogVariant;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.world.biome.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.NoteBlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

public class WildEntityEvents {
    private static final ResourceLocation SWAMP_BIOME = new ResourceLocation("minecraft", "swamp");

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof FrogEntity frog)) {
            return;
        }
        if (event.getEntity() instanceof MagmaCube magmaCube && magmaCube.getSize() == 1) {
            event.getDrops().clear();
            Item froglight = switch (frog.getVariant()) {
                case WARM -> ModItems.PEARLESCENT_FROGLIGHT.get();
                case COLD -> ModItems.VERDANT_FROGLIGHT.get();
                default -> ModItems.OCHRE_FROGLIGHT.get();
            };
            event.getDrops().add(new ItemEntity(
                    magmaCube.level,
                    magmaCube.getX(), magmaCube.getY(), magmaCube.getZ(),
                    new ItemStack(froglight)
            ));
        } else if (event.getEntity() instanceof Slime slime && slime.getType() == EntityType.SLIME && slime.getSize() == 1) {
            event.getDrops().clear();
            event.getDrops().add(new ItemEntity(
                    slime.level,
                    slime.getX(), slime.getY(), slime.getZ(),
                    new ItemStack(Items.SLIME_BALL, 1)
            ));
        }
    }

    @SubscribeEvent
    public void onNoteBlockPlay(NoteBlockEvent.Play event) {
        if (event.getWorld() instanceof Level level && !level.isClientSide) {
            BlockPos pos = event.getPos();
            List<AllayEntity> allays = level.getEntitiesOfClass(AllayEntity.class, new AABB(pos).inflate(16.0D));
            for (AllayEntity allay : allays) {
                allay.hearNoteblock(pos);
            }
        }
    }

    @SubscribeEvent
    public void onJukeboxInteract(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getWorld();
        if (level.isClientSide) return;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.JUKEBOX)) return;

        boolean hasRecord = state.getValue(JukeboxBlock.HAS_RECORD);
        if (hasRecord) {
            notifyAllaysJukebox(level, pos, false);
        } else if (event.getItemStack().getItem() instanceof RecordItem) {
            notifyAllaysJukebox(level, pos, true);
        }
    }

    @SubscribeEvent
    public void onJukeboxBreak(BlockEvent.BreakEvent event) {
        if (event.getWorld() instanceof Level level && !level.isClientSide && event.getState().is(Blocks.JUKEBOX)) {
            notifyAllaysJukebox(level, event.getPos(), false);
        }
    }

    private static void notifyAllaysJukebox(Level level, BlockPos pos, boolean playing) {
        List<AllayEntity> allays = level.getEntitiesOfClass(AllayEntity.class, new AABB(pos).inflate(10.0D));
        for (AllayEntity allay : allays) {
            allay.setJukeboxPlaying(pos, playing);
        }
    }

    @SubscribeEvent
    public void onBiomeLoading(BiomeLoadingEvent event) {
        if (SWAMP_BIOME.equals(event.getName()) && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_FROG)) {
            event.getSpawns().addSpawn(
                    MobCategory.CREATURE,
                    new MobSpawnSettings.SpawnerData(ModEntities.FROG.get(), 10, 2, 5)
            );
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getWorld().isClientSide
                && event.getPlayer() instanceof net.minecraft.server.level.ServerPlayer sp
                && event.getItemStack().is(Items.LEAD)
                && event.getTarget() instanceof FrogEntity frog) {
            switch (frog.getVariant()) {
                case TEMPERATE -> fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.LEASH_FROG_TEMPERATE.trigger(sp);
                case WARM -> fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.LEASH_FROG_WARM.trigger(sp);
                case COLD -> fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.LEASH_FROG_COLD.trigger(sp);
            }
        }
    }

    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getSpawnReason() == MobSpawnType.NATURAL && event.getEntityLiving() instanceof Monster) {
            BlockPos pos = new BlockPos(event.getX(), event.getY(), event.getZ());
            if (event.getWorld().getBiome(pos).is(ModBiomes.DEEP_DARK_KEY)) {
                event.setResult(Event.Result.DENY);
            }
        }
    }
}

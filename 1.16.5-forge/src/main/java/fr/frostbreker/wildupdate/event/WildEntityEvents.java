package fr.frostbreker.wildupdate.event;

import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraft.entity.AgeableEntity;
import fr.frostbreker.wildupdate.entity.GoatHorns;
import fr.frostbreker.wildupdate.init.ModWorldGen;
import fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraftforge.event.entity.player.PlayerEvent;
import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import fr.frostbreker.wildupdate.init.ModEntities;
import fr.frostbreker.wildupdate.init.ModItems;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.JukeboxBlock;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.MagmaCubeEntity;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.monster.SlimeEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.MusicDiscItem;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.MobSpawnInfo;
import net.minecraft.world.server.ServerWorld;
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
        if (!(event.getSource().getEntity() instanceof FrogEntity)) {
            return;
        }
        FrogEntity frog = (FrogEntity) event.getSource().getEntity();
        if (event.getEntity() instanceof MagmaCubeEntity && ((MagmaCubeEntity) event.getEntity()).getSize() == 1) {
            MagmaCubeEntity magmaCube = (MagmaCubeEntity) event.getEntity();
            event.getDrops().clear();
            Item froglight;
            switch (frog.getVariant()) {
                case WARM:
                    froglight = ModItems.PEARLESCENT_FROGLIGHT.get();
                    break;
                case COLD:
                    froglight = ModItems.VERDANT_FROGLIGHT.get();
                    break;
                default:
                    froglight = ModItems.OCHRE_FROGLIGHT.get();
                    break;
            }
            event.getDrops().add(new ItemEntity(
                    magmaCube.level,
                    magmaCube.getX(), magmaCube.getY(), magmaCube.getZ(),
                    new ItemStack(froglight)
            ));
        } else if (event.getEntity() instanceof SlimeEntity
                && event.getEntity().getType() == EntityType.SLIME
                && ((SlimeEntity) event.getEntity()).getSize() == 1) {
            SlimeEntity slime = (SlimeEntity) event.getEntity();
            event.getDrops().clear();
            event.getDrops().add(new ItemEntity(
                    slime.level,
                    slime.getX(), slime.getY(), slime.getZ(),
                    new ItemStack(Items.SLIME_BALL, 1)
            ));
        }
    }

    @SubscribeEvent
    public void onGoatJoin(EntityJoinWorldEvent event) {
        if (!event.getWorld().isClientSide && GoatHorns.isGoat(event.getEntity())) {
            GoatHorns.onJoin((AgeableEntity) event.getEntity(), event.getWorld().getRandom());
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (GoatHorns.isGoat(event.getTarget()) && event.getPlayer() instanceof ServerPlayerEntity) {
            GoatHorns.sendTo((ServerPlayerEntity) event.getPlayer(), (AgeableEntity) event.getTarget());
        }
    }

    @SubscribeEvent
    public void onItemPickup(PlayerEvent.ItemPickupEvent event) {
        ItemEntity item = event.getOriginalEntity();
        if (event.getPlayer() instanceof ServerPlayerEntity && item.getThrower() != null
                && ((ServerPlayerEntity) event.getPlayer()).getLevel().getEntity(item.getThrower()) instanceof AllayEntity) {
            ModCriteriaTriggers.ALLAY_DELIVER_ITEM.trigger((ServerPlayerEntity) event.getPlayer());
        }
    }

    @SubscribeEvent
    public void onJukeboxInteract(PlayerInteractEvent.RightClickBlock event) {
        World level = event.getWorld();
        if (level.isClientSide) return;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.JUKEBOX)) return;

        boolean hasRecord = state.getValue(JukeboxBlock.HAS_RECORD);
        if (hasRecord) {
            notifyAllaysJukebox(level, pos, false);
        } else if (event.getItemStack().getItem() instanceof MusicDiscItem) {
            notifyAllaysJukebox(level, pos, true);
        }
    }

    @SubscribeEvent
    public void onJukeboxBreak(BlockEvent.BreakEvent event) {
        if (event.getWorld() instanceof World && !((World) event.getWorld()).isClientSide && event.getState().is(Blocks.JUKEBOX)) {
            notifyAllaysJukebox((World) event.getWorld(), event.getPos(), false);
        }
    }

    private static void notifyAllaysJukebox(World level, BlockPos pos, boolean playing) {
        List<AllayEntity> allays = level.getEntitiesOfClass(AllayEntity.class, new AxisAlignedBB(pos).inflate(10.0D));
        for (AllayEntity allay : allays) {
            allay.setJukeboxPlaying(pos, playing);
        }
    }

    @SubscribeEvent
    public void onBiomeLoading(BiomeLoadingEvent event) {
        if (SWAMP_BIOME.equals(event.getName()) && BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_FROG)) {
            event.getSpawns().addSpawn(
                    EntityClassification.CREATURE,
                    new MobSpawnInfo.Spawners(ModEntities.FROG.get(), 10, 2, 5)
            );
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getWorld().isClientSide
                && event.getPlayer() instanceof net.minecraft.entity.player.ServerPlayerEntity
                && event.getItemStack().getItem() == Items.LEAD
                && event.getTarget() instanceof FrogEntity) {
            net.minecraft.entity.player.ServerPlayerEntity sp = (net.minecraft.entity.player.ServerPlayerEntity) event.getPlayer();
            FrogEntity frog = (FrogEntity) event.getTarget();
            switch (frog.getVariant()) {
                case WARM: fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.LEASH_FROG_WARM.trigger(sp); break;
                case COLD: fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.LEASH_FROG_COLD.trigger(sp); break;
                default: fr.frostbreker.wildupdate.advancement.ModCriteriaTriggers.LEASH_FROG_TEMPERATE.trigger(sp); break;
            }
        }
    }

    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getSpawnReason() == SpawnReason.NATURAL
                && event.getEntityLiving() instanceof MonsterEntity
                && event.getWorld() instanceof ServerWorld) {
            ServerWorld sw = (ServerWorld) event.getWorld();
            BlockPos pos = new BlockPos(event.getX(), event.getY(), event.getZ());
            if (sw.dimension() == World.OVERWORLD && (DeepDarkZone.isDeepDark(sw.getBiome(pos))
                    || sw.structureFeatureManager().getStructureAt(pos, false, ModWorldGen.ANCIENT_CITY.get()).isValid())) {
                event.setResult(Event.Result.DENY);
            }
        }
    }
}

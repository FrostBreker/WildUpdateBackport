package fr.frostbreker.wildupdate.event;

import fr.frostbreker.wildupdate.advancement.WildAdvancements;
import fr.frostbreker.wildupdate.entity.EntityAllay;
import fr.frostbreker.wildupdate.entity.EntityFrog;
import fr.frostbreker.wildupdate.init.ModBlocks;
import fr.frostbreker.wildupdate.world.DeepDarkZone;
import net.minecraft.block.Block;
import net.minecraft.block.BlockJukebox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.IMob;
import net.minecraft.init.Blocks;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import java.util.List;

public class WildEntityEvents {
    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getSource().getTrueSource() instanceof EntityFrog)) return;
        EntityFrog frog = (EntityFrog) event.getSource().getTrueSource();
        if (event.getEntityLiving() instanceof EntityMagmaCube && ((EntityMagmaCube) event.getEntityLiving()).getSlimeSize() == 1) {
            event.getDrops().clear();
            Block light = frog.getVariant() == EntityFrog.Variant.WARM ? ModBlocks.PEARLESCENT_FROGLIGHT
                    : frog.getVariant() == EntityFrog.Variant.COLD ? ModBlocks.VERDANT_FROGLIGHT
                    : ModBlocks.OCHRE_FROGLIGHT;
            event.getDrops().add(new EntityItem(frog.world, event.getEntityLiving().posX, event.getEntityLiving().posY, event.getEntityLiving().posZ, new ItemStack(light)));
        } else if (event.getEntityLiving() instanceof EntitySlime && !(event.getEntityLiving() instanceof EntityMagmaCube)
                && ((EntitySlime) event.getEntityLiving()).getSlimeSize() == 1) {
            event.getDrops().clear();
            event.getDrops().add(new EntityItem(frog.world, event.getEntityLiving().posX, event.getEntityLiving().posY, event.getEntityLiving().posZ, new ItemStack(Items.SLIME_BALL, 1)));
        }
    }

    @SubscribeEvent
    public void onItemPickup(PlayerEvent.ItemPickupEvent event) {
        if (event.player instanceof EntityPlayerMP && EntityAllay.threw(event.getOriginalEntity())) {
            WildAdvancements.ALLAY_DELIVER_ITEM.trigger((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntityPlayer() instanceof EntityPlayerMP) || event.getItemStack().getItem() != Items.LEAD || !(event.getTarget() instanceof EntityFrog)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityPlayer();
        switch (((EntityFrog) event.getTarget()).getVariant()) {
            case WARM:
                WildAdvancements.LEASH_FROG_WARM.trigger(player);
                break;
            case COLD:
                WildAdvancements.LEASH_FROG_COLD.trigger(player);
                break;
            default:
                WildAdvancements.LEASH_FROG_TEMPERATE.trigger(player);
                break;
        }
    }

    @SubscribeEvent
    public void onJukeboxInteract(PlayerInteractEvent.RightClickBlock event) {
        World w = event.getWorld();
        if (w.isRemote) return;
        IBlockState state = w.getBlockState(event.getPos());
        if (state.getBlock() != Blocks.JUKEBOX) return;
        boolean hasRecord = state.getValue(BlockJukebox.HAS_RECORD);
        if (hasRecord) {
            notifyAllays(w, event.getPos(), false);
        } else if (event.getItemStack().getItem() instanceof ItemRecord) {
            notifyAllays(w, event.getPos(), true);
        }
    }

    @SubscribeEvent
    public void onJukeboxBreak(BlockEvent.BreakEvent event) {
        if (!event.getWorld().isRemote && event.getState().getBlock() == Blocks.JUKEBOX) {
            notifyAllays(event.getWorld(), event.getPos(), false);
        }
    }

    private static void notifyAllays(World w, BlockPos pos, boolean playing) {
        List<EntityAllay> list = w.getEntitiesWithinAABB(EntityAllay.class, new AxisAlignedBB(pos).grow(10.0D));
        for (EntityAllay a : list) {
            a.setJukeboxPlaying(pos, playing);
        }
    }

    @SubscribeEvent
    public void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntityLiving() instanceof IMob && !event.isSpawner()
                && DeepDarkZone.isDeepDark(event.getWorld(), new BlockPos(event.getX(), event.getY(), event.getZ()))) {
            event.setResult(Event.Result.DENY);
        }
    }
}

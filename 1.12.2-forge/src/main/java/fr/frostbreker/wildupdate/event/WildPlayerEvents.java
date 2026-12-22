package fr.frostbreker.wildupdate.event;

import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerRespawnEvent;

public class WildPlayerEvents {
    private static final String TAG_DEATH = "wildupdate_last_death";

    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("dim", player.dimension);
            BlockPos pos = player.getPosition();
            tag.setInteger("x", pos.getX());
            tag.setInteger("y", pos.getY());
            tag.setInteger("z", pos.getZ());
            player.getEntityData().setTag(TAG_DEATH, tag);
            sync(player);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        EntityPlayer oldP = event.getOriginal();
        EntityPlayer newP = event.getEntityPlayer();
        if (oldP.getEntityData().hasKey(TAG_DEATH, 10)) {
            newP.getEntityData().setTag(TAG_DEATH, oldP.getEntityData().getCompoundTag(TAG_DEATH).copy());
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) sync((EntityPlayerMP) event.player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) sync((EntityPlayerMP) event.player);
    }

    @SubscribeEvent
    public void onDimChange(PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) sync((EntityPlayerMP) event.player);
    }

    private static void sync(EntityPlayerMP player) {
        if (player.getEntityData().hasKey(TAG_DEATH, 10)) {
            NBTTagCompound tag = player.getEntityData().getCompoundTag(TAG_DEATH);
            WildNetwork.CHANNEL.sendTo(
                    new WildNetwork.PacketLastDeath(true, tag.getInteger("dim"),
                            new BlockPos(tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"))),
                    player
            );
        } else {
            WildNetwork.CHANNEL.sendTo(new WildNetwork.PacketLastDeath(false, 0, null), player);
        }
    }
}

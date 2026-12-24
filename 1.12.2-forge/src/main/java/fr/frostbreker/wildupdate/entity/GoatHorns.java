package fr.frostbreker.wildupdate.entity;

import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityList;
import fr.frostbreker.wildupdate.item.GoatHornInstrument;
import fr.frostbreker.wildupdate.item.ItemGoatHorn;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import java.util.Random;

/**
 * The two horns that a goat of 1.19 can lose. They are kept in the persistent data of the goat, on both sides. The goat
 * itself belongs to Caves and Cliffs Backport: without that mod, horns are only found in pillager outposts.
 */
public final class GoatHorns {
    private static final String LEFT = "HasLeftHorn";
    private static final String RIGHT = "HasRightHorn";

    private static final String SPAWNED = "HornsChosen";
    private static final ResourceLocation GOAT = new ResourceLocation("cavesandcliffs", "goat");

    private GoatHorns() {
    }

    public static boolean isGoat(Entity entity) {
        return entity instanceof EntityAgeable && GOAT.equals(EntityList.getKey(entity));
    }

    public static boolean isScreaming(EntityAgeable goat) {
        return goat.writeToNBT(new NBTTagCompound()).getBoolean("IsScreamingGoat");
    }

    public static boolean hasLeft(EntityAgeable goat) {
        return has(goat, LEFT);
    }

    public static boolean hasRight(EntityAgeable goat) {
        return has(goat, RIGHT);
    }

    /** A goat from before the mod has both. */
    private static boolean has(EntityAgeable goat, String horn) {
        NBTTagCompound data = goat.getEntityData();
        return !goat.isChild() && (!data.hasKey(horn) || data.getBoolean(horn));
    }

    public static void set(EntityAgeable goat, boolean left, boolean right) {
        goat.getEntityData().setBoolean(LEFT, left);
        goat.getEntityData().setBoolean(RIGHT, right);
        if (!goat.world.isRemote) {
            WildNetwork.sendToTracking(goat, packet(goat));
        }
    }

    public static void sendTo(EntityPlayerMP player, EntityAgeable goat) {
        NBTTagCompound data = goat.getEntityData();
        if (data.hasKey(LEFT) || data.hasKey(RIGHT)) {
            WildNetwork.sendTo(player, packet(goat));
        }
    }

    private static WildNetwork.PacketGoatHorns packet(EntityAgeable goat) {
        NBTTagCompound data = goat.getEntityData();
        return new WildNetwork.PacketGoatHorns(goat.getEntityId(), !data.hasKey(LEFT) || data.getBoolean(LEFT),
                !data.hasKey(RIGHT) || data.getBoolean(RIGHT));
    }

    /** One goat in ten spawns with a single horn. A kid grows both. */
    public static void onJoin(EntityAgeable goat, Random random) {
        NBTTagCompound data = goat.getEntityData();
        if (data.getBoolean(SPAWNED)) {
            return;
        }
        data.setBoolean(SPAWNED, true);
        if (!goat.isChild() && random.nextFloat() < 0.1F) {
            boolean loseLeft = random.nextBoolean();
            set(goat, !loseLeft, loseLeft);
        }
    }

    /** Drops one of the horns that are left. */
    public static boolean drop(EntityAgeable goat) {
        boolean left = hasLeft(goat);
        boolean right = hasRight(goat);
        if (!left && !right) {
            return false;
        }
        boolean loseLeft = left && (!right || goat.getRNG().nextBoolean());
        set(goat, left && !loseLeft, right && loseLeft);

        // Both horns of a goat play the same sound.
        Random instruments = new Random(goat.getUniqueID().hashCode());
        ItemStack horn = ItemGoatHorn.create(isScreaming(goat)
                ? GoatHornInstrument.randomScreaming(instruments)
                : GoatHornInstrument.randomRegular(instruments));
        EntityItem item = new EntityItem(goat.world, goat.posX, goat.posY, goat.posZ, horn);
        item.motionX = MathHelper.nextDouble(goat.getRNG(), -0.2D, 0.2D);
        item.motionY = MathHelper.nextDouble(goat.getRNG(), 0.3D, 0.7D);
        item.motionZ = MathHelper.nextDouble(goat.getRNG(), -0.2D, 0.2D);
        goat.world.spawnEntity(item);
        return true;
    }
}

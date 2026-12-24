package fr.frostbreker.wildupdate.entity;

import fr.frostbreker.wildupdate.item.GoatHornInstrument;
import fr.frostbreker.wildupdate.item.GoatHornItem;
import fr.frostbreker.wildupdate.network.GoatHornsPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.Random;

/** The two horns that a goat of 1.19 can lose. They are kept in the persistent data of the goat, on both sides. */
public final class GoatHorns {
    private static final String LEFT = "HasLeftHorn";
    private static final String RIGHT = "HasRightHorn";

    private GoatHorns() {
    }

    public static boolean hasLeft(Goat goat) {
        return has(goat, LEFT);
    }

    public static boolean hasRight(Goat goat) {
        return has(goat, RIGHT);
    }

    /** A goat from before the mod has both. */
    private static boolean has(Goat goat, String horn) {
        CompoundTag data = goat.getPersistentData();
        return !goat.isBaby() && (!data.contains(horn) || data.getBoolean(horn));
    }

    public static void set(Goat goat, boolean left, boolean right) {
        goat.getPersistentData().putBoolean(LEFT, left);
        goat.getPersistentData().putBoolean(RIGHT, right);
        if (!goat.level.isClientSide) {
            WildNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> goat), packet(goat));
        }
    }

    public static void sendTo(ServerPlayer player, Goat goat) {
        CompoundTag data = goat.getPersistentData();
        if (data.contains(LEFT) || data.contains(RIGHT)) {
            WildNetwork.sendToPlayer(player, packet(goat));
        }
    }

    private static GoatHornsPacket packet(Goat goat) {
        CompoundTag data = goat.getPersistentData();
        return new GoatHornsPacket(goat.getId(), !data.contains(LEFT) || data.getBoolean(LEFT),
                !data.contains(RIGHT) || data.getBoolean(RIGHT));
    }

    /** One goat in ten spawns with a single horn. */
    public static void onSpawn(Goat goat, Random random) {
        if (!goat.isBaby() && random.nextFloat() < 0.1F) {
            boolean loseLeft = random.nextBoolean();
            set(goat, !loseLeft, loseLeft);
        }
    }

    /** Drops one of the horns that are left. */
    public static boolean drop(Goat goat) {
        boolean left = hasLeft(goat);
        boolean right = hasRight(goat);
        if (!left && !right) {
            return false;
        }
        boolean loseLeft = left && (!right || goat.getRandom().nextBoolean());
        set(goat, left && !loseLeft, right && loseLeft);

        // Both horns of a goat play the same sound.
        Random instruments = new Random(goat.getUUID().hashCode());
        ItemStack horn = GoatHornItem.create(goat.isScreamingGoat()
                ? GoatHornInstrument.randomScreaming(instruments)
                : GoatHornInstrument.randomRegular(instruments));
        goat.level.addFreshEntity(new ItemEntity(goat.level, goat.getX(), goat.getY(), goat.getZ(), horn,
                Mth.randomBetween(goat.getRandom(), -0.2F, 0.2F),
                Mth.randomBetween(goat.getRandom(), 0.3F, 0.7F),
                Mth.randomBetween(goat.getRandom(), -0.2F, 0.2F)));
        return true;
    }
}

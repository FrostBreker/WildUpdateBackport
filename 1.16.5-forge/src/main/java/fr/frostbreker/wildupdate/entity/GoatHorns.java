package fr.frostbreker.wildupdate.entity;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.AgeableEntity;
import fr.frostbreker.wildupdate.item.GoatHornInstrument;
import fr.frostbreker.wildupdate.item.GoatHornItem;
import fr.frostbreker.wildupdate.network.GoatHornsPacket;
import fr.frostbreker.wildupdate.network.WildNetwork;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.network.PacketDistributor;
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

    private static Field goatField;

    private GoatHorns() {
    }

    public static boolean isGoat(Entity entity) {
        return entity instanceof AgeableEntity && GOAT.equals(entity.getType().getRegistryName());
    }

    /** The goat that a goal of Caves and Cliffs Backport moves. */
    @Nullable
    public static AgeableEntity ownerOf(Goal ram) {
        try {
            if (goatField == null) {
                goatField = ram.getClass().getDeclaredField("goat");
                goatField.setAccessible(true);
            }
            return (AgeableEntity) goatField.get(ram);
        } catch (ReflectiveOperationException | ClassCastException e) {
            return null;
        }
    }

    public static boolean isScreaming(AgeableEntity goat) {
        return goat.saveWithoutId(new CompoundNBT()).getBoolean("IsScreamingGoat");
    }

    public static boolean hasLeft(AgeableEntity goat) {
        return has(goat, LEFT);
    }

    public static boolean hasRight(AgeableEntity goat) {
        return has(goat, RIGHT);
    }

    /** A goat from before the mod has both. */
    private static boolean has(AgeableEntity goat, String horn) {
        CompoundNBT data = goat.getPersistentData();
        return !goat.isBaby() && (!data.contains(horn) || data.getBoolean(horn));
    }

    public static void set(AgeableEntity goat, boolean left, boolean right) {
        goat.getPersistentData().putBoolean(LEFT, left);
        goat.getPersistentData().putBoolean(RIGHT, right);
        if (!goat.level.isClientSide) {
            WildNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> goat), packet(goat));
        }
    }

    public static void sendTo(ServerPlayerEntity player, AgeableEntity goat) {
        CompoundNBT data = goat.getPersistentData();
        if (data.contains(LEFT) || data.contains(RIGHT)) {
            WildNetwork.sendToPlayer(player, packet(goat));
        }
    }

    private static GoatHornsPacket packet(AgeableEntity goat) {
        CompoundNBT data = goat.getPersistentData();
        return new GoatHornsPacket(goat.getId(), !data.contains(LEFT) || data.getBoolean(LEFT),
                !data.contains(RIGHT) || data.getBoolean(RIGHT));
    }

    /** One goat in ten spawns with a single horn. A kid grows both. */
    public static void onJoin(AgeableEntity goat, Random random) {
        CompoundNBT data = goat.getPersistentData();
        if (data.getBoolean(SPAWNED)) {
            return;
        }
        data.putBoolean(SPAWNED, true);
        if (!goat.isBaby() && random.nextFloat() < 0.1F) {
            boolean loseLeft = random.nextBoolean();
            set(goat, !loseLeft, loseLeft);
        }
    }

    /** Drops one of the horns that are left. */
    public static boolean drop(AgeableEntity goat) {
        boolean left = hasLeft(goat);
        boolean right = hasRight(goat);
        if (!left && !right) {
            return false;
        }
        boolean loseLeft = left && (!right || goat.getRandom().nextBoolean());
        set(goat, left && !loseLeft, right && loseLeft);

        // Both horns of a goat play the same sound.
        Random instruments = new Random(goat.getUUID().hashCode());
        ItemStack horn = GoatHornItem.create(isScreaming(goat)
                ? GoatHornInstrument.randomScreaming(instruments)
                : GoatHornInstrument.randomRegular(instruments));
        ItemEntity item = new ItemEntity(goat.level, goat.getX(), goat.getY(), goat.getZ(), horn);
        item.setDeltaMovement(MathHelper.nextFloat(goat.getRandom(), -0.2F, 0.2F),
                MathHelper.nextFloat(goat.getRandom(), 0.3F, 0.7F),
                MathHelper.nextFloat(goat.getRandom(), -0.2F, 0.2F));
        goat.level.addFreshEntity(item);
        return true;
    }
}

package fr.frostbreker.wildupdate.client;

import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

public final class ClientLastDeathData {
    private static boolean hasDeath = false;
    private static int dimension = 0;
    @Nullable
    private static BlockPos pos = null;

    public static void set(boolean has, int dim, @Nullable BlockPos p) {
        hasDeath = has;
        dimension = dim;
        pos = p;
    }

    public static boolean hasDeath() {
        return hasDeath && pos != null;
    }

    public static int getDimension() {
        return dimension;
    }

    @Nullable
    public static BlockPos getPos() {
        return pos;
    }

    private ClientLastDeathData() {
    }
}

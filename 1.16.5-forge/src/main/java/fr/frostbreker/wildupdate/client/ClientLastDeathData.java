package fr.frostbreker.wildupdate.client;

import net.minecraft.util.math.GlobalPos;

import java.util.Optional;

public final class ClientLastDeathData {
    private static Optional<GlobalPos> lastDeathLocation = Optional.empty();

    public static Optional<GlobalPos> getLastDeathLocation() {
        return lastDeathLocation;
    }

    public static void setLastDeathLocation(Optional<GlobalPos> location) {
        lastDeathLocation = location == null ? Optional.empty() : location;
    }

    private ClientLastDeathData() {
    }
}

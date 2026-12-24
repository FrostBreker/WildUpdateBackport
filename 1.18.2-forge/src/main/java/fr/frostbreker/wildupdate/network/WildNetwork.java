package fr.frostbreker.wildupdate.network;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class WildNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            WildUpdateMod.id("main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int nextId = 0;

    public static void register() {
        CHANNEL.registerMessage(
                nextId++,
                LastDeathLocationPacket.class,
                LastDeathLocationPacket::encode,
                LastDeathLocationPacket::decode,
                LastDeathLocationPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                nextId++,
                OpenChestBoatInventoryPacket.class,
                OpenChestBoatInventoryPacket::encode,
                OpenChestBoatInventoryPacket::decode,
                OpenChestBoatInventoryPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );
        CHANNEL.registerMessage(
                nextId++,
                WildLevelEventPacket.class,
                WildLevelEventPacket::encode,
                WildLevelEventPacket::decode,
                WildLevelEventPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                nextId++,
                GoatHornsPacket.class,
                GoatHornsPacket::encode,
                GoatHornsPacket::decode,
                GoatHornsPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    private WildNetwork() {
    }
}

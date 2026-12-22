package fr.frostbreker.wildupdate.network;

import fr.frostbreker.wildupdate.entity.WildChestBoatEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class OpenChestBoatInventoryPacket {
    public OpenChestBoatInventoryPacket() {
    }

    public static void encode(OpenChestBoatInventoryPacket msg, FriendlyByteBuf buf) {
    }

    public static OpenChestBoatInventoryPacket decode(FriendlyByteBuf buf) {
        return new OpenChestBoatInventoryPacket();
    }

    public static void handle(OpenChestBoatInventoryPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.getVehicle() instanceof WildChestBoatEntity chestBoat) {
                chestBoat.openChestMenu(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}

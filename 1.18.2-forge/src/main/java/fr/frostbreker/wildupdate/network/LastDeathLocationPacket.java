package fr.frostbreker.wildupdate.network;

import fr.frostbreker.wildupdate.client.ClientLastDeathData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Supplier;

public class LastDeathLocationPacket {
    @Nullable
    private final GlobalPos location;

    public LastDeathLocationPacket(@Nullable GlobalPos location) {
        this.location = location;
    }

    public static void encode(LastDeathLocationPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.location != null);
        if (msg.location != null) {
            buf.writeResourceLocation(msg.location.dimension().location());
            buf.writeBlockPos(msg.location.pos());
        }
    }

    public static LastDeathLocationPacket decode(FriendlyByteBuf buf) {
        if (buf.readBoolean()) {
            ResourceKey<Level> dim = ResourceKey.create(Registry.DIMENSION_REGISTRY, buf.readResourceLocation());
            BlockPos pos = buf.readBlockPos();
            return new LastDeathLocationPacket(GlobalPos.of(dim, pos));
        }
        return new LastDeathLocationPacket(null);
    }

    public static void handle(LastDeathLocationPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientLastDeathData.setLastDeathLocation(Optional.ofNullable(msg.location))));
        ctx.get().setPacketHandled(true);
    }
}

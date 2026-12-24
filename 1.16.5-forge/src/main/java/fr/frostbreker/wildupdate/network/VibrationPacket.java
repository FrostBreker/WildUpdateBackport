package fr.frostbreker.wildupdate.network;

import fr.frostbreker.wildupdate.client.particle.WildParticlesClient;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** Shows a vibration on its way to a block, or to an entity when the id is not -1. */
public class VibrationPacket {
    private final BlockPos from;
    private final BlockPos to;
    private final int entityId;
    private final int ticks;

    public VibrationPacket(BlockPos from, BlockPos to, int entityId, int ticks) {
        this.from = from;
        this.to = to;
        this.entityId = entityId;
        this.ticks = ticks;
    }

    public static void encode(VibrationPacket msg, PacketBuffer buf) {
        buf.writeBlockPos(msg.from);
        buf.writeBlockPos(msg.to);
        buf.writeInt(msg.entityId);
        buf.writeVarInt(msg.ticks);
    }

    public static VibrationPacket decode(PacketBuffer buf) {
        return new VibrationPacket(buf.readBlockPos(), buf.readBlockPos(), buf.readInt(), buf.readVarInt());
    }

    public static void handle(VibrationPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        WildParticlesClient.showVibration(msg.from, msg.to, msg.entityId, msg.ticks)));
        ctx.get().setPacketHandled(true);
    }
}

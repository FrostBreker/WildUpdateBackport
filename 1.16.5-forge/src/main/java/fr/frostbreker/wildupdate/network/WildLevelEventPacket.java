package fr.frostbreker.wildupdate.network;

import fr.frostbreker.wildupdate.client.particle.WildParticlesClient;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

public class WildLevelEventPacket {
    public static final int EVENT_SCULK_CHARGE = 3006;
    public static final int EVENT_SCULK_SHRIEK = 3007;

    private final int eventType;
    private final BlockPos pos;
    private final int data;

    public WildLevelEventPacket(int eventType, BlockPos pos, int data) {
        this.eventType = eventType;
        this.pos = pos;
        this.data = data;
    }

    public static void encode(WildLevelEventPacket msg, PacketBuffer buf) {
        buf.writeInt(msg.eventType);
        buf.writeBlockPos(msg.pos);
        buf.writeInt(msg.data);
    }

    public static WildLevelEventPacket decode(PacketBuffer buf) {
        return new WildLevelEventPacket(buf.readInt(), buf.readBlockPos(), buf.readInt());
    }

    public static void handle(WildLevelEventPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        WildParticlesClient.handleLevelEvent(msg.eventType, msg.pos, msg.data)));
        ctx.get().setPacketHandled(true);
    }
}

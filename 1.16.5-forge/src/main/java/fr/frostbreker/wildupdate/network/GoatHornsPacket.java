package fr.frostbreker.wildupdate.network;

import net.minecraft.entity.Entity;
import net.minecraft.entity.AgeableEntity;
import fr.frostbreker.wildupdate.entity.GoatHorns;
import net.minecraft.client.Minecraft;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;
import java.util.function.Supplier;

/** Server to client: which horns a goat still has. */
public class GoatHornsPacket {
    private final int goat;
    private final boolean left;
    private final boolean right;

    public GoatHornsPacket(int goat, boolean left, boolean right) {
        this.goat = goat;
        this.left = left;
        this.right = right;
    }

    public static void encode(GoatHornsPacket msg, PacketBuffer buf) {
        buf.writeVarInt(msg.goat);
        buf.writeBoolean(msg.left);
        buf.writeBoolean(msg.right);
    }

    public static GoatHornsPacket decode(PacketBuffer buf) {
        return new GoatHornsPacket(buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
    }

    public static void handle(GoatHornsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Client.handle(msg)));
        ctx.get().setPacketHandled(true);
    }

    private static final class Client {
        static void handle(GoatHornsPacket msg) {
            Minecraft mc = Minecraft.getInstance();
            Entity goat = mc.level == null ? null : mc.level.getEntity(msg.goat);
            if (goat != null && GoatHorns.isGoat(goat)) {
                GoatHorns.set((AgeableEntity) goat, msg.left, msg.right);
            }
        }
    }
}

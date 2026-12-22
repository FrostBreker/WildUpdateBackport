package fr.frostbreker.wildupdate.network;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.ClientLastDeathData;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import java.util.function.BiConsumer;

public final class WildNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(WildUpdateMod.MOD_ID);
    public static BiConsumer<Integer, BlockPos> CLIENT_LEVEL_EVENT_HANDLER = (type, pos) -> {};

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(PacketLastDeath.Handler.class, PacketLastDeath.class, id++, Side.CLIENT);
        CHANNEL.registerMessage(PacketLevelEvent.Handler.class, PacketLevelEvent.class, id++, Side.CLIENT);
    }

    public static class PacketLastDeath implements IMessage {
        private boolean hasDeath;
        private int dimension;
        private int x, y, z;

        public PacketLastDeath() {
        }

        public PacketLastDeath(boolean hasDeath, int dimension, @Nullable BlockPos pos) {
            this.hasDeath = hasDeath && pos != null;
            this.dimension = dimension;
            if (pos != null) {
                this.x = pos.getX();
                this.y = pos.getY();
                this.z = pos.getZ();
            }
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.hasDeath = buf.readBoolean();
            if (this.hasDeath) {
                this.dimension = buf.readInt();
                this.x = buf.readInt();
                this.y = buf.readInt();
                this.z = buf.readInt();
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.hasDeath);
            if (this.hasDeath) {
                buf.writeInt(this.dimension);
                buf.writeInt(this.x);
                buf.writeInt(this.y);
                buf.writeInt(this.z);
            }
        }

        public static class Handler implements IMessageHandler<PacketLastDeath, IMessage> {
            @Override
            public IMessage onMessage(PacketLastDeath msg, MessageContext ctx) {
                Minecraft.getMinecraft().addScheduledTask(() ->
                        ClientLastDeathData.set(msg.hasDeath, msg.dimension, msg.hasDeath ? new BlockPos(msg.x, msg.y, msg.z) : null));
                return null;
            }
        }
    }

    public static class PacketLevelEvent implements IMessage {
        public static final int EVENT_SCULK_CHARGE = 3006;
        public static final int EVENT_SCULK_SHRIEK = 3007;

        private int eventType;
        private int x, y, z;

        public PacketLevelEvent() {
        }

        public PacketLevelEvent(int eventType, BlockPos pos) {
            this.eventType = eventType;
            this.x = pos.getX();
            this.y = pos.getY();
            this.z = pos.getZ();
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.eventType = buf.readInt();
            this.x = buf.readInt();
            this.y = buf.readInt();
            this.z = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.eventType);
            buf.writeInt(this.x);
            buf.writeInt(this.y);
            buf.writeInt(this.z);
        }

        public static class Handler implements IMessageHandler<PacketLevelEvent, IMessage> {
            @Override
            public IMessage onMessage(PacketLevelEvent msg, MessageContext ctx) {
                Minecraft.getMinecraft().addScheduledTask(() ->
                        CLIENT_LEVEL_EVENT_HANDLER.accept(msg.eventType, new BlockPos(msg.x, msg.y, msg.z)));
                return null;
            }
        }
    }

    private WildNetwork() {
    }
}

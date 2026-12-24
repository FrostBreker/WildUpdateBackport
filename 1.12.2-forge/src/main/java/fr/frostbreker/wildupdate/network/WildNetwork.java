package fr.frostbreker.wildupdate.network;

import fr.frostbreker.wildupdate.entity.EntityWildChestBoat;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.util.WildParticle;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/** The packets of the mod. The client side lives in the proxy, so that a dedicated server never loads it. */
public final class WildNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(WildUpdateMod.MOD_ID);

    private WildNetwork() {
    }

    public static void register() {
        int id = 0;
        register(PacketLastDeath.class, id++);
        register(PacketLevelEvent.class, id++);
        register(PacketVibration.class, id++);
        register(PacketParticle.class, id++);
        register(PacketGoatHorns.class, id++);
        CHANNEL.registerMessage(new OpenChestBoatHandler(), PacketOpenChestBoat.class, id, Side.SERVER);
    }

    private static <T extends ClientMessage> void register(Class<T> type, int id) {
        CHANNEL.registerMessage(new ClientHandler<T>(), type, id, Side.CLIENT);
    }

    public static void sendAround(World world, BlockPos pos, double range, IMessage message) {
        CHANNEL.sendToAllAround(message, new NetworkRegistry.TargetPoint(world.provider.getDimension(),
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, range));
    }

    public static void sendToTracking(Entity entity, IMessage message) {
        CHANNEL.sendToAllTracking(message, entity);
    }

    public static void sendTo(EntityPlayerMP player, IMessage message) {
        CHANNEL.sendTo(message, player);
    }

    /** Shows particles to everybody within 32 blocks, like {@code WorldServer.spawnParticle}. */
    public static void sendParticles(World world, WildParticle type, double x, double y, double z, int count, double spreadX, double spreadY, double spreadZ, double speed) {
        CHANNEL.sendToAllAround(new PacketParticle(type, x, y, z, count, spreadX, spreadY, spreadZ, speed),
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), x, y, z, 32.0D));
    }

    /** A message that the client runs on its main thread. */
    public abstract static class ClientMessage implements IMessage {
        abstract void run();
    }

    private static final class ClientHandler<T extends ClientMessage> implements IMessageHandler<T, IMessage> {
        @Override
        public IMessage onMessage(T message, MessageContext context) {
            FMLCommonHandler.instance().getWorldThread(context.netHandler).addScheduledTask(() -> message.run());
            return null;
        }
    }

    /** The inventory key opens the chest of the boat that the player rides. */
    public static class PacketOpenChestBoat implements IMessage {
        @Override
        public void fromBytes(ByteBuf buf) {
        }

        @Override
        public void toBytes(ByteBuf buf) {
        }
    }

    private static final class OpenChestBoatHandler implements IMessageHandler<PacketOpenChestBoat, IMessage> {
        @Override
        public IMessage onMessage(PacketOpenChestBoat message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.getRidingEntity() instanceof EntityWildChestBoat) {
                    player.displayGUIChest((EntityWildChestBoat) player.getRidingEntity());
                }
            });
            return null;
        }
    }

    private static void writePos(ByteBuf buf, BlockPos pos) {
        buf.writeLong(pos.toLong());
    }

    private static BlockPos readPos(ByteBuf buf) {
        return BlockPos.fromLong(buf.readLong());
    }

    public static class PacketLastDeath extends ClientMessage {
        private boolean hasDeath;
        private int dimension;
        private BlockPos pos = BlockPos.ORIGIN;

        public PacketLastDeath() {
        }

        public PacketLastDeath(boolean hasDeath, int dimension, @Nullable BlockPos pos) {
            this.hasDeath = hasDeath && pos != null;
            this.dimension = dimension;
            this.pos = pos == null ? BlockPos.ORIGIN : pos;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.hasDeath = buf.readBoolean();
            this.dimension = buf.readInt();
            this.pos = readPos(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.hasDeath);
            buf.writeInt(this.dimension);
            writePos(buf, this.pos);
        }

        @Override
        void run() {
            WildUpdateMod.proxy.setLastDeath(this.hasDeath, this.dimension, this.pos);
        }
    }

    /** Sculk that spreads, or a shrieker that shrieks. */
    public static class PacketLevelEvent extends ClientMessage {
        public static final int EVENT_SCULK_CHARGE = 3006;
        public static final int EVENT_SCULK_SHRIEK = 3007;

        private int eventType;
        private BlockPos pos = BlockPos.ORIGIN;
        private int data;

        public PacketLevelEvent() {
        }

        public PacketLevelEvent(int eventType, BlockPos pos, int data) {
            this.eventType = eventType;
            this.pos = pos;
            this.data = data;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.eventType = buf.readInt();
            this.pos = readPos(buf);
            this.data = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.eventType);
            writePos(buf, this.pos);
            buf.writeInt(this.data);
        }

        @Override
        void run() {
            WildUpdateMod.proxy.handleLevelEvent(this.eventType, this.pos, this.data);
        }
    }

    /** A wave from a sound to the block or to the entity that hears it. */
    public static class PacketVibration extends ClientMessage {
        private BlockPos from = BlockPos.ORIGIN;
        private BlockPos to = BlockPos.ORIGIN;
        private int entityId;
        private int ticks;

        public PacketVibration() {
        }

        /** @param entityId the listener, or -1 for a block */
        public PacketVibration(BlockPos from, BlockPos to, int entityId, int ticks) {
            this.from = from;
            this.to = to;
            this.entityId = entityId;
            this.ticks = ticks;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.from = readPos(buf);
            this.to = readPos(buf);
            this.entityId = buf.readInt();
            this.ticks = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            writePos(buf, this.from);
            writePos(buf, this.to);
            buf.writeInt(this.entityId);
            buf.writeInt(this.ticks);
        }

        @Override
        void run() {
            WildUpdateMod.proxy.showVibration(this.from, this.to, this.entityId, this.ticks);
        }
    }

    public static class PacketParticle extends ClientMessage {
        private int type;
        private int count;
        private final double[] values = new double[7];

        public PacketParticle() {
        }

        PacketParticle(WildParticle type, double x, double y, double z, int count, double spreadX, double spreadY, double spreadZ, double speed) {
            this.type = type.ordinal();
            this.count = count;
            double[] given = {x, y, z, spreadX, spreadY, spreadZ, speed};
            System.arraycopy(given, 0, this.values, 0, given.length);
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.type = buf.readByte();
            this.count = buf.readInt();
            for (int i = 0; i < this.values.length; i++) {
                this.values[i] = buf.readDouble();
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeByte(this.type);
            buf.writeInt(this.count);
            for (double value : this.values) {
                buf.writeDouble(value);
            }
        }

        @Override
        void run() {
            WildParticle[] types = WildParticle.values();
            if (this.type >= 0 && this.type < types.length) {
                WildUpdateMod.proxy.showParticles(types[this.type], this.values, Math.min(this.count, 1000));
            }
        }
    }

    /** Which horns a goat still has. */
    public static class PacketGoatHorns extends ClientMessage {
        private int entityId;
        private boolean left;
        private boolean right;

        public PacketGoatHorns() {
        }

        public PacketGoatHorns(int entityId, boolean left, boolean right) {
            this.entityId = entityId;
            this.left = left;
            this.right = right;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entityId = buf.readInt();
            this.left = buf.readBoolean();
            this.right = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entityId);
            buf.writeBoolean(this.left);
            buf.writeBoolean(this.right);
        }

        @Override
        void run() {
            WildUpdateMod.proxy.setGoatHorns(this.entityId, this.left, this.right);
        }
    }
}

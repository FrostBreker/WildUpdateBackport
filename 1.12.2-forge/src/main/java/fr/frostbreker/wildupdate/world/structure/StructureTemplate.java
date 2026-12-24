package fr.frostbreker.wildupdate.world.structure;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.common.util.Constants;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One building part, read from {@code assets/wildupdate/structures}. */
public final class StructureTemplate {
    private static final Map<String, StructureTemplate> CACHE = new HashMap<>();

    public final BlockPos size;
    public final List<BlockInfo> blocks = new ArrayList<>();
    public final List<Jigsaw> jigsaws = new ArrayList<>();

    public static final class BlockInfo {
        public final BlockPos pos;
        public final IBlockState state;
        /** The loot table of a chest, or null. */
        public final ResourceLocation loot;
        /** What a chest or a furnace holds, or null. */
        public final NBTTagList items;
        /** The direction of a skull. */
        public final int skullRotation;

        private BlockInfo(BlockPos pos, IBlockState state, ResourceLocation loot, NBTTagList items, int skullRotation) {
            this.pos = pos;
            this.state = state;
            this.loot = loot;
            this.items = items;
            this.skullRotation = skullRotation;
        }
    }

    /** The place where another part can be attached. */
    public static final class Jigsaw {
        public final BlockPos pos;
        public final EnumFacing front;
        public final EnumFacing top;
        public final String name;
        public final String target;
        public final String pool;
        public final boolean rollable;

        private Jigsaw(BlockPos pos, EnumFacing front, EnumFacing top, String name, String target, String pool, boolean rollable) {
            this.pos = pos;
            this.front = front;
            this.top = top;
            this.name = name;
            this.target = target;
            this.pool = pool;
            this.rollable = rollable;
        }

        public Jigsaw rotate(Rotation rotation) {
            return new Jigsaw(transform(this.pos, Mirror.NONE, rotation, BlockPos.ORIGIN), rotation.rotate(this.front), rotation.rotate(this.top),
                    this.name, this.target, this.pool, this.rollable);
        }

        /** Whether the two places face each other and have matching names. */
        public boolean fits(Jigsaw other) {
            return this.front == other.front.getOpposite() && (this.rollable || this.top == other.top) && this.target.equals(other.name);
        }
    }

    private StructureTemplate(NBTTagCompound tag) {
        this.size = readPos(tag.getTagList("size", Constants.NBT.TAG_INT));
        NBTTagList palette = tag.getTagList("palette", Constants.NBT.TAG_COMPOUND);
        IBlockState[] states = new IBlockState[palette.tagCount()];
        for (int i = 0; i < states.length; i++) {
            states[i] = readState(palette.getCompoundTagAt(i));
        }
        NBTTagList list = tag.getTagList("blocks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound block = list.getCompoundTagAt(i);
            this.blocks.add(new BlockInfo(readPos(block.getTagList("pos", Constants.NBT.TAG_INT)), states[block.getInteger("state")],
                    block.hasKey("loot") ? new ResourceLocation(block.getString("loot")) : null,
                    block.hasKey("items") ? block.getTagList("items", Constants.NBT.TAG_COMPOUND) : null, block.getInteger("rot")));
        }
        list = tag.getTagList("jigsaws", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound jigsaw = list.getCompoundTagAt(i);
            this.jigsaws.add(new Jigsaw(readPos(jigsaw.getTagList("pos", Constants.NBT.TAG_INT)), EnumFacing.byName(jigsaw.getString("front")),
                    EnumFacing.byName(jigsaw.getString("top")), jigsaw.getString("name"), jigsaw.getString("target"), jigsaw.getString("pool"),
                    jigsaw.getString("joint").equals("rollable")));
        }
    }

    /** One block of space where a feature grows, held by the block under it. */
    private StructureTemplate() {
        this.size = new BlockPos(1, 1, 1);
        this.jigsaws.add(new Jigsaw(BlockPos.ORIGIN, EnumFacing.DOWN, EnumFacing.SOUTH, "bottom", "empty", "empty", true));
    }

    static StructureTemplate feature() {
        return new StructureTemplate();
    }

    /** The part with this name; an unreadable part is empty, so the rest of the building still generates. */
    public static synchronized StructureTemplate get(String name) {
        return CACHE.computeIfAbsent(name, StructureTemplate::read);
    }

    private static StructureTemplate read(String name) {
        String path = "/assets/" + WildUpdateMod.MOD_ID + "/structures/" + name + ".nbt";
        try (InputStream in = StructureTemplate.class.getResourceAsStream(path)) {
            if (in != null) {
                return new StructureTemplate(CompressedStreamTools.readCompressed(in));
            }
            WildUpdateMod.LOGGER.error("Missing structure {}", path);
        } catch (IOException e) {
            WildUpdateMod.LOGGER.error("Unreadable structure {}", path, e);
        }
        return new StructureTemplate(new NBTTagCompound());
    }

    private static BlockPos readPos(NBTTagList list) {
        return new BlockPos(list.getIntAt(0), list.getIntAt(1), list.getIntAt(2));
    }

    private static IBlockState readState(NBTTagCompound tag) {
        Block block = Block.REGISTRY.getObject(new ResourceLocation(tag.getString("Name")));
        if (block == Blocks.AIR && tag.hasKey("Else")) {
            // Without Nether Update
            return readState(tag.getCompoundTag("Else"));
        }
        if (block == Blocks.AIR && !tag.getString("Name").equals("minecraft:air")) {
            WildUpdateMod.LOGGER.error("Unknown block in a structure: {}", tag);
        }
        IBlockState state = block.getDefaultState();
        NBTTagCompound properties = tag.getCompoundTag("Properties");
        for (String key : properties.getKeySet()) {
            IProperty<?> property = block.getBlockState().getProperty(key);
            if (property != null) {
                state = with(state, property, properties.getString(key));
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> IBlockState with(IBlockState state, IProperty<T> property, String value) {
        com.google.common.base.Optional<T> parsed = property.parseValue(value);
        return parsed.isPresent() ? state.withProperty(property, parsed.get()) : state;
    }

    /** Mirrors the position in the pivot, then turns it around the pivot. */
    public static BlockPos transform(BlockPos pos, Mirror mirror, Rotation rotation, BlockPos pivot) {
        int x = mirror == Mirror.FRONT_BACK ? -pos.getX() : pos.getX();
        int z = mirror == Mirror.LEFT_RIGHT ? -pos.getZ() : pos.getZ();
        int px = pivot.getX();
        int pz = pivot.getZ();
        switch (rotation) {
            case CLOCKWISE_90:
                return new BlockPos(px + pz - z, pos.getY(), pz - px + x);
            case CLOCKWISE_180:
                return new BlockPos(px + px - x, pos.getY(), pz + pz - z);
            case COUNTERCLOCKWISE_90:
                return new BlockPos(px - pz + z, pos.getY(), px + pz - x);
            default:
                return new BlockPos(x, pos.getY(), z);
        }
    }

    /** The space that the part takes, relative to its origin. */
    public StructureBoundingBox box(BlockPos origin, Mirror mirror, Rotation rotation, BlockPos pivot) {
        BlockPos a = transform(BlockPos.ORIGIN, mirror, rotation, pivot).add(origin);
        BlockPos b = transform(this.size.add(-1, -1, -1), mirror, rotation, pivot).add(origin);
        return StructureBoundingBox.createProper(a.getX(), a.getY(), a.getZ(), b.getX(), b.getY(), b.getZ());
    }
}

package fr.frostbreker.wildupdate.world.structure;

import fr.frostbreker.wildupdate.world.GenWorld;
import fr.frostbreker.wildupdate.world.feature.SculkPatch;
import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityLockableLoot;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A building part with its place in the world. */
public final class PlacedPiece {
    /** Changes the blocks of the part while it is built. */
    public interface Processor {
        /** The block to place, or null to keep what is there. */
        IBlockState process(World world, BlockPos pos, IBlockState state, Random random);
    }

    public final StructureTemplate template;
    public final BlockPos origin;
    public final Mirror mirror;
    public final Rotation rotation;
    public final BlockPos pivot;
    public final StructureBoundingBox box;
    /** The places where this part meets another one: the ground is flat around them. */
    public final List<BlockPos> junctions = new ArrayList<>();
    /** Null for the sculk that grows between the houses. */
    private final Processor processor;

    public PlacedPiece(StructureTemplate template, BlockPos origin, Mirror mirror, Rotation rotation, BlockPos pivot, Processor processor) {
        this.template = template;
        this.origin = origin;
        this.mirror = mirror;
        this.rotation = rotation;
        this.pivot = pivot;
        this.processor = processor;
        this.box = template.box(origin, mirror, rotation, pivot);
    }

    public PlacedPiece(StructureTemplate template, BlockPos origin, Rotation rotation, Processor processor) {
        this(template, origin, Mirror.NONE, rotation, BlockPos.ORIGIN, processor);
    }

    /** The area starts in the middle of the first of the four chunks that are loaded. */
    private void growSculk(World world, StructureBoundingBox area) {
        if (area.isVecInside(this.origin)) {
            GenWorld level = GenWorld.generating(world, area.minX >> 4, area.minZ >> 4);
            SculkPatch.grow(level, new Random(MathHelper.getPositionRandom(this.origin)), this.origin, 1, 3);
        }
    }

    /** Builds what lies within the area. */
    public void place(World world, StructureBoundingBox area) {
        if (!this.box.intersectsWith(area)) {
            return;
        }
        if (this.processor == null) {
            this.growSculk(world, area);
            return;
        }
        // A wire or a lever between two chunks must not leave an item while the second half is missing.
        boolean restoring = world.restoringBlockSnapshots;
        world.restoringBlockSnapshots = true;
        List<BlockPos> chests = new ArrayList<>();
        List<IBlockState> chestStates = new ArrayList<>();
        for (StructureTemplate.BlockInfo info : this.template.blocks) {
            BlockPos pos = StructureTemplate.transform(info.pos, this.mirror, this.rotation, this.pivot).add(this.origin);
            if (!area.isVecInside(pos)) {
                continue;
            }
            Random random = new Random(MathHelper.getPositionRandom(pos));
            IBlockState state = this.processor.process(world, pos, info.state, random);
            if (state == null) {
                continue;
            }
            state = state.withMirror(this.mirror).withRotation(this.rotation);
            world.setBlockState(pos, state, 2 | 16);
            Block block = state.getBlock();
            if (block == Blocks.CHEST) {
                chests.add(pos);
                chestStates.add(state);
            }
            TileEntity tile = block.hasTileEntity(state) ? world.getTileEntity(pos) : null;
            if (tile instanceof TileEntityLockableLoot && info.loot != null) {
                ((TileEntityLockableLoot) tile).setLootTable(info.loot, random.nextLong());
            } else if (tile instanceof IInventory && info.items != null) {
                for (int i = 0; i < info.items.tagCount(); i++) {
                    NBTTagCompound item = info.items.getCompoundTagAt(i);
                    ((IInventory) tile).setInventorySlotContents(item.getByte("Slot"), new ItemStack(item));
                }
            } else if (tile instanceof TileEntitySkull) {
                ((TileEntitySkull) tile).setSkullRotation(this.rotation.rotate(info.skullRotation, 16));
            }
        }
        // A chest turns its neighbours when it is placed: put the directions back.
        for (int i = 0; i < chests.size(); i++) {
            if (world.getBlockState(chests.get(i)).getBlock() instanceof BlockChest) {
                world.setBlockState(chests.get(i), chestStates.get(i), 2 | 16);
            }
        }
        world.restoringBlockSnapshots = restoring;
    }
}

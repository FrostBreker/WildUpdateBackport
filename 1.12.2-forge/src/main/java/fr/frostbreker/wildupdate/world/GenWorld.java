package fr.frostbreker.wildupdate.world;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * The world as the sculk and the features see it. While a chunk generates only four chunks are loaded, and a look at
 * another one would generate it too, and so on: outside of them everything is bedrock.
 */
public final class GenWorld {
    private final World world;
    private final boolean generating;
    private final int minX;
    private final int minZ;

    private GenWorld(World world, boolean generating, int minX, int minZ) {
        this.world = world;
        this.generating = generating;
        this.minX = minX;
        this.minZ = minZ;
    }

    /** A world where players are. */
    public static GenWorld live(World world) {
        return new GenWorld(world, false, 0, 0);
    }

    /** @param chunkX the chunk that generates */
    public static GenWorld generating(World world, int chunkX, int chunkZ) {
        return new GenWorld(world, true, chunkX << 4, chunkZ << 4);
    }

    public World world() {
        return this.world;
    }

    public boolean isGenerating() {
        return this.generating;
    }

    private boolean isInside(BlockPos pos, int margin) {
        return !this.generating || pos.getX() >= this.minX + margin && pos.getX() < this.minX + 32 - margin
                && pos.getZ() >= this.minZ + margin && pos.getZ() < this.minZ + 32 - margin;
    }

    /** One block less than the loaded area, so that a block can look at its neighbours. */
    public boolean canWrite(BlockPos pos) {
        return pos.getY() >= 0 && pos.getY() <= 255 && this.isInside(pos, 1);
    }

    public boolean isLoaded(BlockPos pos) {
        return this.generating ? this.isInside(pos, 0) : this.world.isBlockLoaded(pos);
    }

    public IBlockState getBlockState(BlockPos pos) {
        return this.isInside(pos, 0) ? this.world.getBlockState(pos) : Blocks.BEDROCK.getDefaultState();
    }

    public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
        return this.canWrite(pos) && this.world.setBlockState(pos, state, this.generating ? 2 | 16 : flags);
    }

    public boolean isAir(BlockPos pos) {
        return isAir(this.getBlockState(pos));
    }

    public static boolean isAir(IBlockState state) {
        return state.getMaterial() == Material.AIR;
    }

    public static boolean isWaterSource(IBlockState state) {
        return state.getBlock() == Blocks.WATER && state.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0;
    }

    /** This side of the block is a full square. */
    public boolean isFaceSturdy(BlockPos pos, EnumFacing side) {
        return this.isInside(pos, 0) && this.world.getBlockState(pos).getBlockFaceShape(this.world, pos, side) == BlockFaceShape.SOLID;
    }

    /** The world is silent while it generates. */
    public void playSound(BlockPos pos, SoundEvent sound, SoundCategory category, float volume, float pitch) {
        if (!this.generating) {
            this.world.playSound(null, pos, sound, category, volume, pitch);
        }
    }

    /** The first free block over the ground, the sea and the leaves. */
    public BlockPos surface(BlockPos pos) {
        return new BlockPos(pos.getX(), this.world.getHeight(pos.getX(), pos.getZ()), pos.getZ());
    }

    /** From centre to centre. */
    public static boolean closerThan(BlockPos a, BlockPos b, double distance) {
        return a.distanceSq(b) < distance * distance;
    }
}

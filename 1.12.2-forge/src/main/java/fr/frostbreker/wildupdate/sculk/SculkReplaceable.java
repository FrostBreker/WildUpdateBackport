package fr.frostbreker.wildupdate.sculk;

import com.google.common.collect.ImmutableSet;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;

/** The blocks that sculk takes over: 1.12 has no tags. */
public final class SculkReplaceable {
    private static final String[] OTHER_MODS = {
            "cavesandcliffs:deepslate", "cavesandcliffs:tuff", "cavesandcliffs:calcite", "cavesandcliffs:smooth_basalt",
            "cavesandcliffs:dripstone_block", "cavesandcliffs:rooted_dirt", "cavesandcliffs:moss_block", "wildupdate:mud",
            "wildupdate:muddy_mangrove_roots", "netherite:soul_soil", "netherite:basalt", "netherite:blackstone",
            "netherite:crimson_nylium", "netherite:warped_nylium"};
    private static final String[] BUILDINGS = {
            "cavesandcliffs:cobbled_deepslate", "cavesandcliffs:deepslate_bricks", "cavesandcliffs:deepslate_tiles",
            "cavesandcliffs:cracked_deepslate_bricks", "cavesandcliffs:cracked_deepslate_tiles", "cavesandcliffs:polished_deepslate"};
    private static Set<Block> natural;
    private static Set<Block> built;

    private SculkReplaceable() {
    }

    private static void load() {
        natural = new HashSet<>(ImmutableSet.of(Blocks.DIRT, Blocks.GRASS, Blocks.MYCELIUM, Blocks.SAND, Blocks.GRAVEL, Blocks.CLAY,
                Blocks.SOUL_SAND, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.NETHERRACK, Blocks.END_STONE, Blocks.HARDENED_CLAY,
                Blocks.STAINED_HARDENED_CLAY));
        built = new HashSet<>();
        add(natural, OTHER_MODS);
        add(built, BUILDINGS);
    }

    private static void add(Set<Block> set, String[] names) {
        for (String name : names) {
            Block block = Block.REGISTRY.getObject(new ResourceLocation(name));
            if (block != Blocks.AIR) {
                set.add(block);
            }
        }
    }

    public static boolean inWorld(IBlockState state) {
        if (natural == null) {
            load();
        }
        if (state.getBlock() == Blocks.STONE) {
            return state.getValue(BlockStone.VARIANT).isNatural();
        }
        return natural.contains(state.getBlock());
    }

    /** Ancient Cities are built of blocks that sculk only covers while they generate. */
    public static boolean inWorldGen(IBlockState state) {
        return inWorld(state) || built.contains(state.getBlock());
    }
}

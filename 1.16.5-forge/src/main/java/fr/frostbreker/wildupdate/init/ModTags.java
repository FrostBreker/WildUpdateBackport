package fr.frostbreker.wildupdate.init;

import net.minecraft.block.Block;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ITag;
import net.minecraft.util.ResourceLocation;

public final class ModTags {
    public static final class Blocks {
        public static final ITag.INamedTag<Block> CONVERTABLE_TO_MUD = BlockTags.createOptional(new ResourceLocation("minecraft", "convertable_to_mud"));
        public static final ITag.INamedTag<Block> MANGROVE_LOGS = BlockTags.createOptional(new ResourceLocation("minecraft", "mangrove_logs"));
        public static final ITag.INamedTag<Block> MANGROVE_LOGS_CAN_GROW_THROUGH = BlockTags.createOptional(new ResourceLocation("minecraft", "mangrove_logs_can_grow_through"));
        public static final ITag.INamedTag<Block> MANGROVE_ROOTS_CAN_GROW_THROUGH = BlockTags.createOptional(new ResourceLocation("minecraft", "mangrove_roots_can_grow_through"));
        public static final ITag.INamedTag<Block> FROGS_SPAWNABLE_ON = BlockTags.createOptional(new ResourceLocation("minecraft", "frogs_spawnable_on"));
        public static final ITag.INamedTag<Block> FROG_PREFER_JUMP_TO = BlockTags.createOptional(new ResourceLocation("minecraft", "frog_prefer_jump_to"));
        public static final ITag.INamedTag<Block> SCULK_REPLACEABLE = BlockTags.createOptional(new ResourceLocation("minecraft", "sculk_replaceable"));
        public static final ITag.INamedTag<Block> SCULK_REPLACEABLE_WORLD_GEN = BlockTags.createOptional(new ResourceLocation("minecraft", "sculk_replaceable_world_gen"));
        public static final ITag.INamedTag<Block> SNAPS_GOAT_HORN = BlockTags.createOptional(new ResourceLocation("minecraft", "snaps_goat_horn"));

        private Blocks() {
        }

        /** Loads the class during mod construction: an optional tag created after the first tag load stays unbound. */
        public static void init() {
        }
    }

    private ModTags() {
    }
}

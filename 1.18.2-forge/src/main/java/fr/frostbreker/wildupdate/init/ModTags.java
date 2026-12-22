package fr.frostbreker.wildupdate.init;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    public static final class Blocks {
        public static final TagKey<Block> CONVERTABLE_TO_MUD = mcBlock("convertable_to_mud");
        public static final TagKey<Block> MANGROVE_LOGS = mcBlock("mangrove_logs");
        public static final TagKey<Block> MANGROVE_LOGS_CAN_GROW_THROUGH = mcBlock("mangrove_logs_can_grow_through");
        public static final TagKey<Block> MANGROVE_ROOTS_CAN_GROW_THROUGH = mcBlock("mangrove_roots_can_grow_through");
        public static final TagKey<Block> SNAPS_GOAT_HORN = mcBlock("snaps_goat_horn");
        public static final TagKey<Block> FROGS_SPAWNABLE_ON = mcBlock("frogs_spawnable_on");
        public static final TagKey<Block> FROG_PREFER_JUMP_TO = mcBlock("frog_prefer_jump_to");
        public static final TagKey<Block> SCULK_REPLACEABLE = mcBlock("sculk_replaceable");
        public static final TagKey<Block> SCULK_REPLACEABLE_WORLD_GEN = mcBlock("sculk_replaceable_world_gen");
        public static final TagKey<Block> DAMPENS_VIBRATIONS = mcBlock("dampens_vibrations");

        private static TagKey<Block> mcBlock(String path) {
            return TagKey.create(Registry.BLOCK_REGISTRY, new ResourceLocation("minecraft", path));
        }

        private Blocks() {
        }
    }

    private ModTags() {
    }
}

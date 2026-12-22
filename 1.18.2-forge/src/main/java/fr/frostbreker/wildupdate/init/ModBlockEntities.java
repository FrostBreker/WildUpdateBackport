package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.SculkCatalystBlockEntity;
import fr.frostbreker.wildupdate.block.SculkShriekerBlockEntity;
import fr.frostbreker.wildupdate.block.WildSignBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITIES, WildUpdateMod.MOD_ID);

    public static final RegistryObject<BlockEntityType<WildSignBlockEntity>> SIGN =
            BLOCK_ENTITIES.register("sign", () -> BlockEntityType.Builder.of(
                    WildSignBlockEntity::new,
                    ModBlocks.MANGROVE_SIGN.get(),
                    ModBlocks.MANGROVE_WALL_SIGN.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<SculkCatalystBlockEntity>> SCULK_CATALYST =
            BLOCK_ENTITIES.register("sculk_catalyst", () -> BlockEntityType.Builder.of(
                    SculkCatalystBlockEntity::new,
                    ModBlocks.SCULK_CATALYST.get()
            ).build(null));

    public static final RegistryObject<BlockEntityType<SculkShriekerBlockEntity>> SCULK_SHRIEKER =
            BLOCK_ENTITIES.register("sculk_shrieker", () -> BlockEntityType.Builder.of(
                    SculkShriekerBlockEntity::new,
                    ModBlocks.SCULK_SHRIEKER.get()
            ).build(null));

    private ModBlockEntities() {
    }
}

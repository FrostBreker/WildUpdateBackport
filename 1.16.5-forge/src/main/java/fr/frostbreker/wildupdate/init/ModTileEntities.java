package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.block.SculkCatalystTileEntity;
import fr.frostbreker.wildupdate.block.SculkSensorTileEntity;
import fr.frostbreker.wildupdate.block.SculkShriekerTileEntity;
import fr.frostbreker.wildupdate.block.WildSignTileEntity;
import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModTileEntities {
    public static final DeferredRegister<TileEntityType<?>> TILE_ENTITIES =
            DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, WildUpdateMod.MOD_ID);

    public static final RegistryObject<TileEntityType<WildSignTileEntity>> SIGN =
            TILE_ENTITIES.register("sign", () -> TileEntityType.Builder.of(
                    WildSignTileEntity::new,
                    ModBlocks.MANGROVE_SIGN.get(),
                    ModBlocks.MANGROVE_WALL_SIGN.get()
            ).build(null));

    public static final RegistryObject<TileEntityType<SculkCatalystTileEntity>> SCULK_CATALYST =
            TILE_ENTITIES.register("sculk_catalyst", () -> TileEntityType.Builder.of(
                    SculkCatalystTileEntity::new,
                    ModBlocks.SCULK_CATALYST.get()
            ).build(null));

    public static final RegistryObject<TileEntityType<SculkShriekerTileEntity>> SCULK_SHRIEKER =
            TILE_ENTITIES.register("sculk_shrieker", () -> TileEntityType.Builder.of(
                    SculkShriekerTileEntity::new,
                    ModBlocks.SCULK_SHRIEKER.get()
            ).build(null));

    public static final RegistryObject<TileEntityType<SculkSensorTileEntity>> SCULK_SENSOR =
            TILE_ENTITIES.register("sculk_sensor", () -> TileEntityType.Builder.of(
                    SculkSensorTileEntity::new,
                    ModBlocks.SCULK_SENSOR.get()
            ).build(null));

    private ModTileEntities() {
    }
}

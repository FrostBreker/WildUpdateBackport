package fr.frostbreker.wildupdate.world.structure;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.EntityAllay;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.gen.structure.WoodlandMansionPieces;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.Random;

/** Since 1.19 the four cages of the prison of a Woodland Mansion hold 1 to 3 Allays each. */
public final class MansionAllays {
    private static final String PRISON = "2x2_a1";
    private static final int[][] CAGES = {{2, 2, 8}, {4, 2, 2}, {5, 2, 12}, {12, 2, 12}};
    private static MapGenBase mansions;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMapGen(InitMapGenEvent event) {
        if (event.getType() == InitMapGenEvent.EventType.WOODLAND_MANSION) {
            mansions = event.getNewGen();
        }
    }

    /** Fills the cages that this chunk has built. */
    public static void generate(World world, Random random, int chunkX, int chunkZ) {
        if (!(mansions instanceof MapGenStructure) || !BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ALLAY)) {
            return;
        }
        int x = chunkX * 16 + 8;
        int z = chunkZ * 16 + 8;
        StructureBoundingBox area = new StructureBoundingBox(x, z, x + 15, z + 15);
        Long2ObjectMap<StructureStart> starts = ObfuscationReflectionHelper.getPrivateValue(MapGenStructure.class, (MapGenStructure) mansions, "field_75053_d");
        for (StructureStart start : new ArrayList<>(starts.values())) {
            if (start.isSizeableStructure() && start.getBoundingBox().intersectsWith(area)) {
                for (StructureComponent piece : start.getComponents()) {
                    if (piece instanceof WoodlandMansionPieces.MansionTemplate && piece.getBoundingBox().intersectsWith(area)) {
                        fillCages(world, random, area, piece.createStructureBaseNBT());
                    }
                }
            }
        }
    }

    private static void fillCages(World world, Random random, StructureBoundingBox area, NBTTagCompound piece) {
        if (!piece.getString("Template").equals(PRISON)) {
            return;
        }
        PlacementSettings settings = new PlacementSettings().setRotation(Rotation.valueOf(piece.getString("Rot"))).setMirror(Mirror.valueOf(piece.getString("Mi")));
        for (int[] cage : CAGES) {
            BlockPos pos = Template.transformedBlockPos(settings, new BlockPos(cage[0], cage[1], cage[2]))
                    .add(piece.getInteger("TPX"), piece.getInteger("TPY"), piece.getInteger("TPZ"));
            if (!area.isVecInside(pos)) {
                continue;
            }
            for (int i = random.nextInt(3) + 1; i > 0; i--) {
                EntityAllay allay = new EntityAllay(world);
                allay.enablePersistence();
                allay.moveToBlockPosAndAngles(pos, 0.0F, 0.0F);
                allay.onInitialSpawn(world.getDifficultyForLocation(pos), null);
                world.spawnEntity(allay);
            }
        }
    }
}

package fr.frostbreker.wildupdate.mixin;

import fr.frostbreker.frostbackport.api.BackportCapabilities;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import fr.frostbreker.wildupdate.init.ModEntities;
import net.minecraft.entity.SpawnReason;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.world.ISeedReader;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.structure.StructureManager;
import net.minecraft.world.gen.feature.structure.TemplateStructurePiece;
import net.minecraft.world.gen.feature.structure.WoodlandMansionPieces;
import net.minecraft.world.gen.feature.template.PlacementSettings;
import net.minecraft.world.gen.feature.template.Template;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

/** Since 1.19 the four cages of the prison of a Woodland Mansion hold 1 to 3 Allays each. */
@Mixin(TemplateStructurePiece.class)
public abstract class WoodlandMansionPieceMixin {
    @Unique
    private static final String PRISON = "2x2_a1";
    @Unique
    private static final int[][] CAGES = {{2, 2, 8}, {4, 2, 2}, {5, 2, 12}, {12, 2, 12}};

    @Shadow
    protected PlacementSettings placeSettings;
    @Shadow
    protected BlockPos templatePosition;

    @Inject(method = "postProcess", at = @At("TAIL"))
    private void wildupdate$fillCages(ISeedReader level, StructureManager structures, ChunkGenerator generator, Random random, MutableBoundingBox box, ChunkPos chunk, BlockPos pivot, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof WoodlandMansionPieces.MansionTemplate && ((MansionTemplateAccessor) this).wildupdate$getTemplateName().equals(PRISON))
                || !BackportCapabilities.isFeatureEnabled(WildUpdateMod.FEATURE_ALLAY)) {
            return;
        }
        for (int[] cage : CAGES) {
            BlockPos pos = Template.calculateRelativePosition(this.placeSettings, new BlockPos(cage[0], cage[1], cage[2])).offset(this.templatePosition);
            if (!box.isInside(pos)) {
                continue;
            }
            for (int i = random.nextInt(3) + 1; i > 0; i--) {
                AllayEntity allay = ModEntities.ALLAY.get().create(level.getLevel());
                if (allay != null) {
                    allay.setPersistenceRequired();
                    allay.moveTo(pos, 0.0F, 0.0F);
                    allay.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), SpawnReason.STRUCTURE, null, null);
                    level.addFreshEntityWithPassengers(allay);
                }
            }
        }
    }
}

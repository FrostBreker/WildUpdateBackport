package fr.frostbreker.wildupdate.mixin;

import net.minecraft.world.gen.feature.structure.WoodlandMansionPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WoodlandMansionPieces.MansionTemplate.class)
public interface MansionTemplateAccessor {
    @Accessor("templateName")
    String wildupdate$getTemplateName();
}

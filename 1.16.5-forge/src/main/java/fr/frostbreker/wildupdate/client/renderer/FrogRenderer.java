package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.client.model.FrogModel;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.util.ResourceLocation;

public class FrogRenderer extends MobRenderer<FrogEntity, FrogModel> {
    public FrogRenderer(EntityRendererManager manager) {
        super(manager, new FrogModel(), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(FrogEntity entity) {
        return entity.getVariant().getTexture();
    }
}

package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.client.model.FrogModel;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class FrogRenderer extends MobRenderer<FrogEntity, FrogModel> {
    public FrogRenderer(EntityRendererProvider.Context context) {
        super(context, new FrogModel(context.bakeLayer(FrogModel.LAYER_LOCATION)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(FrogEntity entity) {
        return entity.getVariant().getTexture();
    }
}

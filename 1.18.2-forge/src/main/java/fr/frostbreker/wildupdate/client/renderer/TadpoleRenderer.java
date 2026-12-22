package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.TadpoleModel;
import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class TadpoleRenderer extends MobRenderer<TadpoleEntity, TadpoleModel> {
    private static final ResourceLocation TEXTURE = WildUpdateMod.id("textures/entity/tadpole/tadpole.png");

    public TadpoleRenderer(EntityRendererProvider.Context context) {
        super(context, new TadpoleModel(context.bakeLayer(TadpoleModel.LAYER_LOCATION)), 0.14F);
    }

    @Override
    public ResourceLocation getTextureLocation(TadpoleEntity entity) {
        return TEXTURE;
    }
}

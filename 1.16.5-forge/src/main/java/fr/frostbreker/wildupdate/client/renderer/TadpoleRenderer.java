package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.TadpoleModel;
import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.util.ResourceLocation;

public class TadpoleRenderer extends MobRenderer<TadpoleEntity, TadpoleModel> {
    private static final ResourceLocation TEXTURE = WildUpdateMod.id("textures/entity/tadpole/tadpole.png");

    public TadpoleRenderer(EntityRendererManager manager) {
        super(manager, new TadpoleModel(), 0.14F);
    }

    @Override
    public ResourceLocation getTextureLocation(TadpoleEntity entity) {
        return TEXTURE;
    }
}

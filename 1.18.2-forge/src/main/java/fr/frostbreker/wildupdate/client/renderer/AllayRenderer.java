package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.AllayModel;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public class AllayRenderer extends MobRenderer<AllayEntity, AllayModel> {
    private static final ResourceLocation TEXTURE = WildUpdateMod.id("textures/entity/allay/allay.png");

    public AllayRenderer(EntityRendererProvider.Context context) {
        super(context, new AllayModel(context.bakeLayer(AllayModel.LAYER_LOCATION)), 0.4F);
        this.addLayer(new ItemInHandLayer<>(this));
    }

    @Override
    public ResourceLocation getTextureLocation(AllayEntity entity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(AllayEntity entity, BlockPos pos) {
        return 15;
    }
}

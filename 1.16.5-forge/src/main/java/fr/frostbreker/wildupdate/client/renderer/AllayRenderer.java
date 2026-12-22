package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.AllayModel;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HeldItemLayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

public class AllayRenderer extends MobRenderer<AllayEntity, AllayModel> {
    private static final ResourceLocation TEXTURE = WildUpdateMod.id("textures/entity/allay/allay.png");

    public AllayRenderer(EntityRendererManager manager) {
        super(manager, new AllayModel(), 0.4F);
        this.addLayer(new HeldItemLayer<>(this));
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

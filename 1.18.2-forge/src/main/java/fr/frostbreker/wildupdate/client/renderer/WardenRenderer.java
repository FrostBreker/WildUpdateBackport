package fr.frostbreker.wildupdate.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.WardenModel;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class WardenRenderer extends MobRenderer<WardenEntity, WardenModel> {
    private static final ResourceLocation TEXTURE = WildUpdateMod.id("textures/entity/warden/warden.png");
    private static final ResourceLocation BIOLUMINESCENT_LAYER = WildUpdateMod.id("textures/entity/warden/warden_bioluminescent_layer.png");
    private static final ResourceLocation HEART_LAYER = WildUpdateMod.id("textures/entity/warden/warden_heart.png");
    private static final ResourceLocation PULSATING_SPOTS_1 = WildUpdateMod.id("textures/entity/warden/warden_pulsating_spots_1.png");
    private static final ResourceLocation PULSATING_SPOTS_2 = WildUpdateMod.id("textures/entity/warden/warden_pulsating_spots_2.png");

    public WardenRenderer(EntityRendererProvider.Context context) {
        super(context, new WardenModel(context.bakeLayer(WardenModel.LAYER_LOCATION)), 0.9F);
        this.addLayer(new EmissiveOverlayLayer(this, BIOLUMINESCENT_LAYER, (e, pt, age) -> 1.0F));
        this.addLayer(new EmissiveOverlayLayer(this, PULSATING_SPOTS_1, (e, pt, age) -> Math.max(0.0F, Mth.cos(age * 0.045F) * 0.25F)));
        this.addLayer(new EmissiveOverlayLayer(this, PULSATING_SPOTS_2, (e, pt, age) -> Math.max(0.0F, Mth.cos(age * 0.045F + (float) Math.PI) * 0.25F)));
        // They light up when they feel a vibration.
        this.addLayer(new EmissiveOverlayLayer(this, TEXTURE, (e, pt, age) -> e.getTendrilAnimation(pt)));
        this.addLayer(new EmissiveOverlayLayer(this, HEART_LAYER, (e, pt, age) -> e.getHeartAnimation(pt)));
    }

    @Override
    public ResourceLocation getTextureLocation(WardenEntity entity) {
        return TEXTURE;
    }

    @FunctionalInterface
    private interface AlphaFn {
        float getAlpha(WardenEntity entity, float partialTick, float ageInTicks);
    }

    private static class EmissiveOverlayLayer extends RenderLayer<WardenEntity, WardenModel> {
        private final ResourceLocation overlayTex;
        private final AlphaFn alphaFn;

        EmissiveOverlayLayer(RenderLayerParent<WardenEntity, WardenModel> parent, ResourceLocation overlayTex, AlphaFn alphaFn) {
            super(parent);
            this.overlayTex = overlayTex;
            this.alphaFn = alphaFn;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, WardenEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) return;
            float alpha = alphaFn.getAlpha(entity, partialTick, ageInTicks);
            if (alpha <= 0.01F) return;
            VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucent(this.overlayTex));
            if (this.overlayTex == TEXTURE) {
                this.getParentModel().renderTendrils(poseStack, consumer, LightTexture.FULL_BRIGHT, LivingEntityRenderer.getOverlayCoords(entity, 0.0F), alpha);
                return;
            }
            this.getParentModel().renderToBuffer(
                    poseStack, consumer, LightTexture.FULL_BRIGHT,
                    LivingEntityRenderer.getOverlayCoords(entity, 0.0F),
                    1.0F, 1.0F, 1.0F, alpha
            );
        }
    }
}

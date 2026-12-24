package fr.frostbreker.wildupdate.client.renderer;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.WardenModel;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.IEntityRenderer;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;

public class WardenRenderer extends MobRenderer<WardenEntity, WardenModel> {
    private static final int FULL_BRIGHT = 15728880;
    private static final ResourceLocation TEXTURE = WildUpdateMod.id("textures/entity/warden/warden.png");
    private static final ResourceLocation BIOLUMINESCENT_LAYER = WildUpdateMod.id("textures/entity/warden/warden_bioluminescent_layer.png");
    private static final ResourceLocation HEART_LAYER = WildUpdateMod.id("textures/entity/warden/warden_heart.png");
    private static final ResourceLocation PULSATING_SPOTS_1 = WildUpdateMod.id("textures/entity/warden/warden_pulsating_spots_1.png");
    private static final ResourceLocation PULSATING_SPOTS_2 = WildUpdateMod.id("textures/entity/warden/warden_pulsating_spots_2.png");

    public WardenRenderer(EntityRendererManager manager) {
        super(manager, new WardenModel(), 0.9F);
        this.addLayer(new EmissiveOverlayLayer(this, BIOLUMINESCENT_LAYER, (e, pt, age) -> 1.0F));
        this.addLayer(new EmissiveOverlayLayer(this, PULSATING_SPOTS_1, (e, pt, age) -> Math.max(0.0F, MathHelper.cos(age * 0.045F) * 0.25F)));
        this.addLayer(new EmissiveOverlayLayer(this, PULSATING_SPOTS_2, (e, pt, age) -> Math.max(0.0F, MathHelper.cos(age * 0.045F + (float) Math.PI) * 0.25F)));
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

    private static class EmissiveOverlayLayer extends LayerRenderer<WardenEntity, WardenModel> {
        private final ResourceLocation overlayTex;
        private final AlphaFn alphaFn;

        EmissiveOverlayLayer(IEntityRenderer<WardenEntity, WardenModel> parent, ResourceLocation overlayTex, AlphaFn alphaFn) {
            super(parent);
            this.overlayTex = overlayTex;
            this.alphaFn = alphaFn;
        }

        @Override
        public void render(MatrixStack matrixStack, IRenderTypeBuffer bufferSource, int packedLight, WardenEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) return;
            float alpha = alphaFn.getAlpha(entity, partialTick, ageInTicks);
            if (alpha <= 0.01F) return;
            IVertexBuilder consumer = bufferSource.getBuffer(RenderType.entityTranslucent(this.overlayTex));
            if (this.overlayTex == TEXTURE) {
                this.getParentModel().renderTendrils(matrixStack, consumer, FULL_BRIGHT, LivingRenderer.getOverlayCoords(entity, 0.0F), alpha);
                return;
            }
            this.getParentModel().renderToBuffer(
                    matrixStack, consumer, FULL_BRIGHT,
                    LivingRenderer.getOverlayCoords(entity, 0.0F),
                    1.0F, 1.0F, 1.0F, alpha
            );
        }
    }
}

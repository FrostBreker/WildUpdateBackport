package fr.frostbreker.wildupdate.client.model;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.math.MathHelper;

public class TadpoleModel extends EntityModel<TadpoleEntity> {
    private final ModelRenderer body;
    private final ModelRenderer tail;

    public TadpoleModel() {
        this.texWidth = 16;
        this.texHeight = 16;

        this.body = new ModelRenderer(this, 0, 0);
        this.body.setPos(0.0F, 22.0F, -3.0F);
        this.body.addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 3.0F, 0.0F);

        this.tail = new ModelRenderer(this, 0, 0);
        this.tail.setPos(0.0F, 22.0F, 0.0F);
        this.tail.addBox(0.0F, -1.0F, 0.0F, 0.0F, 2.0F, 7.0F, 0.0F);
    }

    @Override
    public void setupAnim(TadpoleEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float factor = entity.isInWater() ? 1.0F : 1.5F;
        this.tail.yRot = -factor * 0.25F * MathHelper.sin(0.3F * ageInTicks);
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
        this.body.render(matrixStack, buffer, packedLight, packedOverlay, r, g, b, a);
        this.tail.render(matrixStack, buffer, packedLight, packedOverlay, r, g, b, a);
    }
}

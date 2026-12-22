package fr.frostbreker.wildupdate.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

public class ModelWarden extends ModelBase {
    private final ModelRenderer body;
    private final ModelRenderer head;
    private final ModelRenderer leftArm;
    private final ModelRenderer rightArm;
    private final ModelRenderer leftLeg;
    private final ModelRenderer rightLeg;

    public ModelWarden() {
        this.textureWidth = 128;
        this.textureHeight = 128;

        this.body = new ModelRenderer(this, 0, 0);
        this.body.setRotationPoint(0.0F, 3.0F, 0.0F);
        this.body.addBox(-9.0F, -13.0F, -4.0F, 18, 21, 11);

        this.head = new ModelRenderer(this, 0, 32);
        this.head.setRotationPoint(0.0F, -13.0F, 0.0F);
        this.head.addBox(-8.0F, -16.0F, -5.0F, 16, 16, 10);
        this.body.addChild(this.head);

        ModelRenderer rightTendril = new ModelRenderer(this, 52, 32);
        rightTendril.setRotationPoint(-8.0F, -12.0F, 0.0F);
        rightTendril.addBox(-16.0F, -13.0F, 0.0F, 16, 16, 0);
        this.head.addChild(rightTendril);

        ModelRenderer leftTendril = new ModelRenderer(this, 58, 0);
        leftTendril.setRotationPoint(8.0F, -12.0F, 0.0F);
        leftTendril.addBox(0.0F, -13.0F, 0.0F, 16, 16, 0);
        this.head.addChild(leftTendril);

        this.rightArm = new ModelRenderer(this, 44, 50);
        this.rightArm.setRotationPoint(-13.0F, -13.0F, 1.0F);
        this.rightArm.addBox(-4.0F, 0.0F, -4.0F, 8, 28, 8);
        this.body.addChild(this.rightArm);

        this.leftArm = new ModelRenderer(this, 0, 58);
        this.leftArm.setRotationPoint(13.0F, -13.0F, 1.0F);
        this.leftArm.addBox(-4.0F, 0.0F, -4.0F, 8, 28, 8);
        this.body.addChild(this.leftArm);

        this.rightLeg = new ModelRenderer(this, 76, 48);
        this.rightLeg.setRotationPoint(-5.9F, 11.0F, 0.0F);
        this.rightLeg.addBox(-3.1F, 0.0F, -3.0F, 6, 13, 6);

        this.leftLeg = new ModelRenderer(this, 76, 76);
        this.leftLeg.setRotationPoint(5.9F, 11.0F, 0.0F);
        this.leftLeg.addBox(-2.9F, 0.0F, -3.0F, 6, 13, 6);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        this.body.render(scale);
        this.leftLeg.render(scale);
        this.rightLeg.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
        this.head.rotateAngleY = netHeadYaw * 0.017453292F;
        this.head.rotateAngleX = headPitch * 0.017453292F;
        float f = Math.min(0.5F, 3.0F * limbSwingAmount);
        float f1 = limbSwing * 0.8662F;
        this.leftLeg.rotateAngleX = MathHelper.cos(f1) * f;
        this.rightLeg.rotateAngleX = MathHelper.cos(f1 + (float) Math.PI) * f;
        this.leftArm.rotateAngleX = -0.8F * MathHelper.cos(f1) * f;
        this.rightArm.rotateAngleX = -0.8F * MathHelper.sin(f1) * f;
    }
}

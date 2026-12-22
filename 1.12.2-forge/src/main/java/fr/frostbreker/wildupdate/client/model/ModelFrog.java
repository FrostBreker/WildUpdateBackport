package fr.frostbreker.wildupdate.client.model;

import fr.frostbreker.wildupdate.entity.EntityFrog;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

public class ModelFrog extends ModelBase {
    private final ModelRenderer body;
    private final ModelRenderer head;
    private final ModelRenderer leftArm;
    private final ModelRenderer rightArm;
    private final ModelRenderer leftLeg;
    private final ModelRenderer rightLeg;

    public ModelFrog() {
        this.textureWidth = 48;
        this.textureHeight = 48;

        this.body = new ModelRenderer(this, 3, 1);
        this.body.setRotationPoint(0.0F, 22.0F, 4.0F);
        this.body.addBox(-3.5F, -2.0F, -8.0F, 7, 3, 9);

        this.head = new ModelRenderer(this, 0, 13);
        this.head.setRotationPoint(0.0F, -2.0F, -1.0F);
        this.head.addBox(-3.5F, -2.0F, -7.0F, 7, 3, 9);
        this.body.addChild(this.head);

        ModelRenderer rightEye = new ModelRenderer(this, 0, 0);
        rightEye.setRotationPoint(-2.0F, -3.0F, -4.5F);
        rightEye.addBox(-1.5F, -1.0F, -1.5F, 3, 2, 3);
        this.head.addChild(rightEye);

        ModelRenderer leftEye = new ModelRenderer(this, 0, 5);
        leftEye.setRotationPoint(2.0F, -3.0F, -4.5F);
        leftEye.addBox(-1.5F, -1.0F, -1.5F, 3, 2, 3);
        this.head.addChild(leftEye);

        this.leftArm = new ModelRenderer(this, 0, 32);
        this.leftArm.setRotationPoint(4.0F, -1.0F, -6.5F);
        this.leftArm.addBox(-1.0F, 0.0F, -1.0F, 2, 3, 3);
        this.body.addChild(this.leftArm);

        this.rightArm = new ModelRenderer(this, 0, 38);
        this.rightArm.setRotationPoint(-4.0F, -1.0F, -6.5F);
        this.rightArm.addBox(-1.0F, 0.0F, -1.0F, 2, 3, 3);
        this.body.addChild(this.rightArm);

        this.leftLeg = new ModelRenderer(this, 14, 25);
        this.leftLeg.setRotationPoint(3.5F, 21.0F, 4.0F);
        this.leftLeg.addBox(-1.0F, 0.0F, -2.0F, 3, 3, 4);

        this.rightLeg = new ModelRenderer(this, 0, 25);
        this.rightLeg.setRotationPoint(-3.5F, 21.0F, 4.0F);
        this.rightLeg.addBox(-2.0F, 0.0F, -2.0F, 3, 3, 4);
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
        this.leftLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F) * 1.2F * limbSwingAmount;
        this.rightLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.2F * limbSwingAmount;
        this.leftArm.rotateAngleX = -this.leftLeg.rotateAngleX;
        this.rightArm.rotateAngleX = -this.rightLeg.rotateAngleX;
        if (entityIn instanceof EntityFrog && ((EntityFrog) entityIn).getActionState() == EntityFrog.STATE_TONGUE) {
            this.head.rotateAngleX = -0.8F;
        } else {
            this.head.rotateAngleX = 0.0F;
        }
    }
}

package fr.frostbreker.wildupdate.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

public class ModelAllay extends ModelBase {
    private final ModelRenderer head;
    private final ModelRenderer body;
    private final ModelRenderer rightArm;
    private final ModelRenderer leftArm;
    private final ModelRenderer rightWing;
    private final ModelRenderer leftWing;

    public ModelAllay() {
        this.textureWidth = 32;
        this.textureHeight = 32;

        this.head = new ModelRenderer(this, 0, 0);
        this.head.setRotationPoint(0.0F, 19.5F, 0.0F);
        this.head.addBox(-2.5F, -5.0F, -2.5F, 5, 5, 5);

        this.body = new ModelRenderer(this, 0, 10);
        this.body.setRotationPoint(0.0F, 19.5F, 0.0F);
        this.body.addBox(-1.5F, 0.0F, -1.0F, 3, 4, 2);

        this.rightArm = new ModelRenderer(this, 23, 0);
        this.rightArm.setRotationPoint(-1.75F, 0.5F, 0.0F);
        this.rightArm.addBox(-0.75F, -0.5F, -1.0F, 1, 4, 2);
        this.body.addChild(this.rightArm);

        this.leftArm = new ModelRenderer(this, 23, 6);
        this.leftArm.setRotationPoint(1.75F, 0.5F, 0.0F);
        this.leftArm.addBox(-0.25F, -0.5F, -1.0F, 1, 4, 2);
        this.body.addChild(this.leftArm);

        this.rightWing = new ModelRenderer(this, 16, 14);
        this.rightWing.setRotationPoint(-0.5F, 0.0F, 0.65F);
        this.rightWing.addBox(0.0F, 1.0F, 0.0F, 0, 5, 8);
        this.body.addChild(this.rightWing);

        this.leftWing = new ModelRenderer(this, 16, 14);
        this.leftWing.setRotationPoint(0.5F, 0.0F, 0.65F);
        this.leftWing.addBox(0.0F, 1.0F, 0.0F, 0, 5, 8);
        this.body.addChild(this.leftWing);
    }

    @Override
    public void render(Entity entityIn, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entityIn);
        this.head.render(scale);
        this.body.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scaleFactor, Entity entityIn) {
        this.head.rotateAngleY = netHeadYaw * 0.017453292F;
        this.head.rotateAngleX = headPitch * 0.017453292F;
        float wing = MathHelper.cos(ageInTicks * 0.35F) * 0.5F;
        this.rightWing.rotateAngleX = 0.436F;
        this.rightWing.rotateAngleY = -0.61F + wing;
        this.leftWing.rotateAngleX = 0.436F;
        this.leftWing.rotateAngleY = 0.61F - wing;
    }
}

package fr.frostbreker.wildupdate.client.model;

import fr.frostbreker.wildupdate.entity.EntityAllay;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

public class ModelAllay extends ModelBase {
    private final ModelRenderer root;
    private final ModelRenderer head;
    private final ModelRenderer body;
    private final ModelRenderer rightArm;
    private final ModelRenderer leftArm;
    private final ModelRenderer rightWing;
    private final ModelRenderer leftWing;

    public ModelAllay() {
        this.textureWidth = 32;
        this.textureHeight = 32;

        this.root = new ModelRenderer(this);
        this.root.setRotationPoint(0.0F, 23.5F, 0.0F);

        this.head = new ModelRenderer(this, 0, 0);
        this.head.setRotationPoint(0.0F, -3.99F, 0.0F);
        this.head.addBox(-2.5F, -5.0F, -2.5F, 5, 5, 5);
        this.root.addChild(this.head);

        this.body = new ModelRenderer(this);
        this.body.setRotationPoint(0.0F, -4.0F, 0.0F);
        this.body.setTextureOffset(0, 10).addBox(-1.5F, 0.0F, -1.0F, 3, 4, 2);
        this.body.setTextureOffset(0, 16).addBox(-1.5F, 0.0F, -1.0F, 3, 5, 2, -0.2F);
        this.root.addChild(this.body);

        this.rightArm = new ModelRenderer(this, 23, 0);
        this.rightArm.setRotationPoint(-1.75F, 0.5F, 0.0F);
        this.rightArm.addBox(-0.75F, -0.5F, -1.0F, 1, 4, 2, -0.01F);
        this.body.addChild(this.rightArm);

        this.leftArm = new ModelRenderer(this, 23, 6);
        this.leftArm.setRotationPoint(1.75F, 0.5F, 0.0F);
        this.leftArm.addBox(-0.25F, -0.5F, -1.0F, 1, 4, 2, -0.01F);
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
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entityIn) {
        EntityAllay entity = (EntityAllay) entityIn;
        this.root.setRotationPoint(0.0F, 23.5F, 0.0F);
        this.root.rotateAngleX = 0.0F;
        this.root.rotateAngleY = 0.0F;
        this.root.rotateAngleZ = 0.0F;
        this.head.rotateAngleX = 0.0F;
        this.head.rotateAngleY = 0.0F;
        this.head.rotateAngleZ = 0.0F;
        this.body.rotateAngleX = 0.0F;
        this.body.rotateAngleY = 0.0F;
        this.body.rotateAngleZ = 0.0F;

        float flapAngle = ageInTicks * 20.0F * ((float) Math.PI / 180F) + limbSwingAmount;
        float wingRot = MathHelper.cos(flapAngle) * (float) Math.PI * 0.15F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float bobPhase = ageInTicks * 9.0F * ((float) Math.PI / 180F);
        float flyBlend = Math.min(limbSwingAmount / 0.3F, 1.0F);
        float idleBlend = 1.0F - flyBlend;
        float holdProgress = entity.getHoldingProgress(partialTick);

        if (entity.isDancing()) {
            float dancePhase = ageInTicks * 8.0F * ((float) Math.PI / 180F) + limbSwingAmount;
            float zRoll = MathHelper.cos(dancePhase) * 16.0F * ((float) Math.PI / 180F);
            float spinProgress = entity.getSpinningProgress(partialTick);
            float headZ = MathHelper.cos(dancePhase) * 14.0F * ((float) Math.PI / 180F);
            float headY = MathHelper.cos(dancePhase) * 30.0F * ((float) Math.PI / 180F);
            this.root.rotateAngleY = entity.isSpinning() ? 12.566371F * spinProgress : this.root.rotateAngleY;
            this.root.rotateAngleZ = zRoll * (1.0F - spinProgress);
            this.head.rotateAngleY = headY * (1.0F - spinProgress);
            this.head.rotateAngleZ = headZ * (1.0F - spinProgress);
        } else {
            this.head.rotateAngleX = headPitch * ((float) Math.PI / 180F);
            this.head.rotateAngleY = netHeadYaw * ((float) Math.PI / 180F);
        }

        this.rightWing.rotateAngleX = 0.43633232F;
        this.rightWing.rotateAngleY = -0.61086524F + wingRot;
        this.leftWing.rotateAngleX = 0.43633232F;
        this.leftWing.rotateAngleY = 0.61086524F - wingRot;

        float bodyTilt = flyBlend * 0.6981317F;
        this.body.rotateAngleX = bodyTilt;
        float armPitch = lerp(holdProgress, bodyTilt, lerp(flyBlend, (-(float) Math.PI / 3F), (-(float) Math.PI / 4F)));
        this.root.rotationPointY += (float) Math.cos(bobPhase) * 0.25F * idleBlend;
        this.rightArm.rotateAngleX = armPitch;
        this.leftArm.rotateAngleX = armPitch;

        float armSwing = idleBlend * (1.0F - holdProgress);
        float armRoll = 0.43633232F - MathHelper.cos(bobPhase + ((float) Math.PI * 1.5F)) * (float) Math.PI * 0.075F * armSwing;
        this.leftArm.rotateAngleZ = -armRoll;
        this.rightArm.rotateAngleZ = armRoll;
        this.rightArm.rotateAngleY = 0.27925268F * holdProgress;
        this.leftArm.rotateAngleY = -0.27925268F * holdProgress;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        this.root.render(scale);
    }

    private static float lerp(float amount, float from, float to) {
        return from + (to - from) * amount;
    }

    /** Both hands hold the item, in front of the body. */
    public void translateToHand(float scale) {
        this.root.postRender(scale);
        this.body.postRender(scale);
        GlStateManager.translate(0.0F, -0.09375F, 0.09375F);
        GlStateManager.rotate((float) Math.toDegrees(this.rightArm.rotateAngleX + 0.43633232F), 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.7F, 0.7F, 0.7F);
        GlStateManager.translate(0.0625F, 0.0F, 0.0F);
    }
}

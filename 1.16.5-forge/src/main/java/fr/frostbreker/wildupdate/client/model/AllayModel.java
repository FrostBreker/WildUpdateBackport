package fr.frostbreker.wildupdate.client.model;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.entity.model.IHasArm;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.HandSide;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3f;

public class AllayModel extends EntityModel<AllayEntity> implements IHasArm {
    private final ModelRenderer root;
    private final ModelRenderer head;
    private final ModelRenderer body;
    private final ModelRenderer rightArm;
    private final ModelRenderer leftArm;
    private final ModelRenderer rightWing;
    private final ModelRenderer leftWing;

    public AllayModel() {
        this.texWidth = 32;
        this.texHeight = 32;

        this.root = new ModelRenderer(this);
        this.root.setPos(0.0F, 23.5F, 0.0F);

        this.head = new ModelRenderer(this, 0, 0);
        this.head.setPos(0.0F, -3.99F, 0.0F);
        this.head.addBox(-2.5F, -5.0F, -2.5F, 5.0F, 5.0F, 5.0F, 0.0F);
        this.root.addChild(this.head);

        this.body = new ModelRenderer(this);
        this.body.setPos(0.0F, -4.0F, 0.0F);
        this.body.texOffs(0, 10).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 4.0F, 2.0F, 0.0F);
        this.body.texOffs(0, 16).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 5.0F, 2.0F, -0.2F);
        this.root.addChild(this.body);

        this.rightArm = new ModelRenderer(this, 23, 0);
        this.rightArm.setPos(-1.75F, 0.5F, 0.0F);
        this.rightArm.addBox(-0.75F, -0.5F, -1.0F, 1.0F, 4.0F, 2.0F, -0.01F);
        this.body.addChild(this.rightArm);

        this.leftArm = new ModelRenderer(this, 23, 6);
        this.leftArm.setPos(1.75F, 0.5F, 0.0F);
        this.leftArm.addBox(-0.25F, -0.5F, -1.0F, 1.0F, 4.0F, 2.0F, -0.01F);
        this.body.addChild(this.leftArm);

        this.rightWing = new ModelRenderer(this, 16, 14);
        this.rightWing.setPos(-0.5F, 0.0F, 0.65F);
        this.rightWing.addBox(0.0F, 1.0F, 0.0F, 0.0F, 5.0F, 8.0F, 0.0F);
        this.body.addChild(this.rightWing);

        this.leftWing = new ModelRenderer(this, 16, 14);
        this.leftWing.setPos(0.5F, 0.0F, 0.65F);
        this.leftWing.addBox(0.0F, 1.0F, 0.0F, 0.0F, 5.0F, 8.0F, 0.0F);
        this.body.addChild(this.leftWing);
    }

    @Override
    public void setupAnim(AllayEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.setPos(0.0F, 23.5F, 0.0F);
        this.root.xRot = 0.0F;
        this.root.yRot = 0.0F;
        this.root.zRot = 0.0F;
        this.head.xRot = 0.0F;
        this.head.yRot = 0.0F;
        this.head.zRot = 0.0F;
        this.body.xRot = 0.0F;
        this.body.yRot = 0.0F;
        this.body.zRot = 0.0F;

        float flapAngle = ageInTicks * 20.0F * ((float) Math.PI / 180F) + limbSwingAmount;
        float wingRot = MathHelper.cos(flapAngle) * (float) Math.PI * 0.15F;
        float partialTick = ageInTicks - (float) entity.tickCount;
        float bobPhase = ageInTicks * 9.0F * ((float) Math.PI / 180F);
        float flyBlend = Math.min(limbSwingAmount / 0.3F, 1.0F);
        float idleBlend = 1.0F - flyBlend;
        float holdProgress = entity.getHoldingItemAnimationProgress(partialTick);

        if (entity.isDancing()) {
            float dancePhase = ageInTicks * 8.0F * ((float) Math.PI / 180F) + limbSwingAmount;
            float zRoll = MathHelper.cos(dancePhase) * 16.0F * ((float) Math.PI / 180F);
            float spinProgress = entity.getSpinningProgress(partialTick);
            float headZ = MathHelper.cos(dancePhase) * 14.0F * ((float) Math.PI / 180F);
            float headY = MathHelper.cos(dancePhase) * 30.0F * ((float) Math.PI / 180F);
            this.root.yRot = entity.isSpinning() ? 12.566371F * spinProgress : this.root.yRot;
            this.root.zRot = zRoll * (1.0F - spinProgress);
            this.head.yRot = headY * (1.0F - spinProgress);
            this.head.zRot = headZ * (1.0F - spinProgress);
        } else {
            this.head.xRot = headPitch * ((float) Math.PI / 180F);
            this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        }

        this.rightWing.xRot = 0.43633232F;
        this.rightWing.yRot = -0.61086524F + wingRot;
        this.leftWing.xRot = 0.43633232F;
        this.leftWing.yRot = 0.61086524F - wingRot;

        float bodyTilt = flyBlend * 0.6981317F;
        this.body.xRot = bodyTilt;
        float armPitch = MathHelper.lerp(holdProgress, bodyTilt, MathHelper.lerp(flyBlend, (-(float) Math.PI / 3F), (-(float) Math.PI / 4F)));
        this.root.y += (float) Math.cos(bobPhase) * 0.25F * idleBlend;
        this.rightArm.xRot = armPitch;
        this.leftArm.xRot = armPitch;

        float armSwing = idleBlend * (1.0F - holdProgress);
        float armRoll = 0.43633232F - MathHelper.cos(bobPhase + ((float) Math.PI * 1.5F)) * (float) Math.PI * 0.075F * armSwing;
        this.leftArm.zRot = -armRoll;
        this.rightArm.zRot = armRoll;
        this.rightArm.yRot = 0.27925268F * holdProgress;
        this.leftArm.yRot = -0.27925268F * holdProgress;
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
        this.root.render(matrixStack, buffer, packedLight, packedOverlay, r, g, b, a);
    }

    @Override
    public void translateToHand(HandSide side, MatrixStack matrixStack) {
        this.root.translateAndRotate(matrixStack);
        this.body.translateAndRotate(matrixStack);
        matrixStack.translate(0.0D, -0.09375D, 0.09375D);
        matrixStack.mulPose(Vector3f.XP.rotation(this.rightArm.xRot + 0.43633232F));
        matrixStack.scale(0.7F, 0.7F, 0.7F);
        matrixStack.translate(0.0625D, 0.0D, 0.0D);
    }
}

package fr.frostbreker.wildupdate.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.allay.AllayEntity;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

import java.util.HashMap;
import java.util.Map;

public class AllayModel extends HierarchicalModel<AllayEntity> implements ArmedModel {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(WildUpdateMod.id("allay"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final Map<ModelPart, PartPose> initialPoses = new HashMap<>();

    public AllayModel(ModelPart rootPart) {
        this.root = rootPart.getChild("root");
        this.head = this.root.getChild("head");
        this.body = this.root.getChild("body");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.rightWing = this.body.getChild("right_wing");
        this.leftWing = this.body.getChild("left_wing");

        store(this.root);
        store(this.head);
        store(this.body);
        store(this.rightArm);
        store(this.leftArm);
        store(this.rightWing);
        store(this.leftWing);
    }

    private void store(ModelPart part) {
        initialPoses.put(part, part.storePose());
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition rootDef = mesh.getRoot();
        PartDefinition root = rootDef.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 23.5F, 0.0F));
        root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -5.0F, -2.5F, 5.0F, 5.0F, 5.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, -3.99F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 4.0F, 2.0F, CubeDeformation.NONE)
                        .texOffs(0, 16).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, -4.0F, 0.0F));
        body.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(23, 0).addBox(-0.75F, -0.5F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.01F)),
                PartPose.offset(-1.75F, 0.5F, 0.0F));
        body.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(23, 6).addBox(-0.25F, -0.5F, -1.0F, 1.0F, 4.0F, 2.0F, new CubeDeformation(-0.01F)),
                PartPose.offset(1.75F, 0.5F, 0.0F));
        body.addOrReplaceChild("right_wing",
                CubeListBuilder.create().texOffs(16, 14).addBox(0.0F, 1.0F, 0.0F, 0.0F, 5.0F, 8.0F, CubeDeformation.NONE),
                PartPose.offset(-0.5F, 0.0F, 0.65F));
        body.addOrReplaceChild("left_wing",
                CubeListBuilder.create().texOffs(16, 14).addBox(0.0F, 1.0F, 0.0F, 0.0F, 5.0F, 8.0F, CubeDeformation.NONE),
                PartPose.offset(0.5F, 0.0F, 0.65F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(AllayEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        for (Map.Entry<ModelPart, PartPose> entry : initialPoses.entrySet()) {
            entry.getKey().loadPose(entry.getValue());
        }
        float flapAngle = ageInTicks * 20.0F * ((float) Math.PI / 180F) + limbSwingAmount;
        float wingRot = Mth.cos(flapAngle) * (float) Math.PI * 0.15F;
        float partialTick = ageInTicks - (float) entity.tickCount;
        float bobPhase = ageInTicks * 9.0F * ((float) Math.PI / 180F);
        float flyBlend = Math.min(limbSwingAmount / 0.3F, 1.0F);
        float idleBlend = 1.0F - flyBlend;
        float holdProgress = entity.getHoldingItemAnimationProgress(partialTick);

        if (entity.isDancing()) {
            float dancePhase = ageInTicks * 8.0F * ((float) Math.PI / 180F) + limbSwingAmount;
            float zRoll = Mth.cos(dancePhase) * 16.0F * ((float) Math.PI / 180F);
            float spinProgress = entity.getSpinningProgress(partialTick);
            float headZ = Mth.cos(dancePhase) * 14.0F * ((float) Math.PI / 180F);
            float headY = Mth.cos(dancePhase) * 30.0F * ((float) Math.PI / 180F);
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
        float armPitch = Mth.lerp(holdProgress, bodyTilt, Mth.lerp(flyBlend, (-(float) Math.PI / 3F), (-(float) Math.PI / 4F)));
        this.root.y += (float) Math.cos(bobPhase) * 0.25F * idleBlend;
        this.rightArm.xRot = armPitch;
        this.leftArm.xRot = armPitch;

        float armSwing = idleBlend * (1.0F - holdProgress);
        float armRoll = 0.43633232F - Mth.cos(bobPhase + ((float) Math.PI * 1.5F)) * (float) Math.PI * 0.075F * armSwing;
        this.leftArm.zRot = -armRoll;
        this.rightArm.zRot = armRoll;
        this.rightArm.yRot = 0.27925268F * holdProgress;
        this.leftArm.yRot = -0.27925268F * holdProgress;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, a);
    }

    @Override
    public void translateToHand(HumanoidArm side, PoseStack poseStack) {
        this.root.translateAndRotate(poseStack);
        this.body.translateAndRotate(poseStack);
        poseStack.translate(0.0D, -0.09375D, 0.09375D);
        poseStack.mulPose(Vector3f.XP.rotation(this.rightArm.xRot + 0.43633232F));
        poseStack.scale(0.7F, 0.7F, 0.7F);
        poseStack.translate(0.0625D, 0.0D, 0.0D);
    }
}

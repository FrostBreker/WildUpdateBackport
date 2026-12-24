package fr.frostbreker.wildupdate.client.model;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import fr.frostbreker.frostbackport.client.anim.AnimationDefinition;
import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.frostbackport.client.anim.KeyframeAnimations;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class WardenModel extends HierarchicalModel<WardenEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(WildUpdateMod.id("warden"), "main");

    private static final Vector3f ANIM_CACHE = new Vector3f();

    private final ModelPart root;
    protected final ModelPart bone;
    protected final ModelPart body;
    protected final ModelPart head;
    protected final ModelPart rightTendril;
    protected final ModelPart leftTendril;
    protected final ModelPart leftLeg;
    protected final ModelPart leftArm;
    protected final ModelPart leftRibcage;
    protected final ModelPart rightArm;
    protected final ModelPart rightLeg;
    protected final ModelPart rightRibcage;

    private final Map<String, ModelPart> partsByName = new HashMap<>();
    private final Map<ModelPart, PartPose> initialPoses = new HashMap<>();

    public WardenModel(ModelPart rootPart) {
        super(RenderType::entityCutoutNoCull);
        this.root = rootPart;
        this.bone = rootPart.getChild("bone");
        this.body = this.bone.getChild("body");
        this.head = this.body.getChild("head");
        this.rightLeg = this.bone.getChild("right_leg");
        this.leftLeg = this.bone.getChild("left_leg");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.rightTendril = this.head.getChild("right_tendril");
        this.leftTendril = this.head.getChild("left_tendril");
        this.rightRibcage = this.body.getChild("right_ribcage");
        this.leftRibcage = this.body.getChild("left_ribcage");

        registerPart("bone", this.bone);
        registerPart("body", this.body);
        registerPart("head", this.head);
        registerPart("right_leg", this.rightLeg);
        registerPart("left_leg", this.leftLeg);
        registerPart("right_arm", this.rightArm);
        registerPart("left_arm", this.leftArm);
        registerPart("right_tendril", this.rightTendril);
        registerPart("left_tendril", this.leftTendril);
        registerPart("right_ribcage", this.rightRibcage);
        registerPart("left_ribcage", this.leftRibcage);
    }

    private void registerPart(String name, ModelPart part) {
        partsByName.put(name, part);
        initialPoses.put(part, part.storePose());
    }

    private void resetAllPoses() {
        for (Map.Entry<ModelPart, PartPose> entry : initialPoses.entrySet()) {
            entry.getKey().loadPose(entry.getValue());
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition bone = root.addOrReplaceChild("bone", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = bone.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-9.0F, -13.0F, -4.0F, 18.0F, 21.0F, 11.0F),
                PartPose.offset(0.0F, -21.0F, 0.0F));
        body.addOrReplaceChild("right_ribcage",
                CubeListBuilder.create().texOffs(90, 11).addBox(-2.0F, -11.0F, -0.1F, 9.0F, 21.0F, 0.0F),
                PartPose.offset(-7.0F, -2.0F, -4.0F));
        body.addOrReplaceChild("left_ribcage",
                CubeListBuilder.create().texOffs(90, 11).mirror().addBox(-7.0F, -11.0F, -0.1F, 9.0F, 21.0F, 0.0F).mirror(false),
                PartPose.offset(7.0F, -2.0F, -4.0F));
        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 32).addBox(-8.0F, -16.0F, -5.0F, 16.0F, 16.0F, 10.0F),
                PartPose.offset(0.0F, -13.0F, 0.0F));
        head.addOrReplaceChild("right_tendril",
                CubeListBuilder.create().texOffs(52, 32).addBox(-16.0F, -13.0F, 0.0F, 16.0F, 16.0F, 0.0F),
                PartPose.offset(-8.0F, -12.0F, 0.0F));
        head.addOrReplaceChild("left_tendril",
                CubeListBuilder.create().texOffs(58, 0).addBox(0.0F, -13.0F, 0.0F, 16.0F, 16.0F, 0.0F),
                PartPose.offset(8.0F, -12.0F, 0.0F));
        body.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(44, 50).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 28.0F, 8.0F),
                PartPose.offset(-13.0F, -13.0F, 1.0F));
        body.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(0, 58).addBox(-4.0F, 0.0F, -4.0F, 8.0F, 28.0F, 8.0F),
                PartPose.offset(13.0F, -13.0F, 1.0F));
        bone.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(76, 48).addBox(-3.1F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F),
                PartPose.offset(-5.9F, -13.0F, 0.0F));
        bone.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(76, 76).addBox(-2.9F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F),
                PartPose.offset(5.9F, -13.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(WardenEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.resetAllPoses();
        float partialTick = ageInTicks - (float) entity.tickCount;
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        animateWalk(limbSwing, limbSwingAmount);
        animateIdlePose(ageInTicks);
        animateTendrils(entity, ageInTicks, partialTick);
        animate(entity.attackAnimationState, WardenAnimations.WARDEN_ATTACK, ageInTicks);
        animate(entity.sonicBoomAnimationState, WardenAnimations.WARDEN_SONIC_BOOM, ageInTicks);
        animate(entity.diggingAnimationState, WardenAnimations.WARDEN_DIG, ageInTicks);
        animate(entity.emergeAnimationState, WardenAnimations.WARDEN_EMERGE, ageInTicks);
        animate(entity.roarAnimationState, WardenAnimations.WARDEN_ROAR, ageInTicks);
        animate(entity.sniffAnimationState, WardenAnimations.WARDEN_SNIFF, ageInTicks);
    }

    private void animateIdlePose(float ageInTicks) {
        float t = ageInTicks * 0.1F;
        float cos = Mth.cos(t);
        float sin = Mth.sin(t);
        this.head.zRot += 0.06F * cos;
        this.head.xRot += 0.06F * sin;
        this.body.zRot += 0.025F * sin;
        this.body.xRot += 0.025F * cos;
    }

    private void animateWalk(float limbSwing, float limbSwingAmount) {
        float f = Math.min(0.5F, 3.0F * limbSwingAmount);
        float f1 = limbSwing * 0.8662F;
        float f2 = Mth.cos(f1);
        float f3 = Mth.sin(f1);
        float f4 = Math.min(0.35F, f);
        this.head.zRot += 0.3F * f3 * f;
        this.head.xRot += 1.2F * Mth.cos(f1 + ((float) Math.PI / 2F)) * f4;
        this.body.zRot = 0.1F * f3 * f;
        this.body.xRot = 1.0F * f2 * f4;
        this.leftLeg.xRot = 1.0F * f2 * f;
        this.rightLeg.xRot = 1.0F * Mth.cos(f1 + (float) Math.PI) * f;
        this.leftArm.xRot = -(0.8F * f2 * f);
        this.leftArm.zRot = 0.0F;
        this.rightArm.xRot = -(0.8F * f3 * f);
        this.rightArm.zRot = 0.0F;
    }

    private void animateTendrils(WardenEntity entity, float ageInTicks, float partialTick) {
        float f = entity.getTendrilAnimation(partialTick) * (float) (Math.cos((double) ageInTicks * 2.25D) * Math.PI * 0.1D);
        this.leftTendril.xRot = f;
        this.rightTendril.xRot = -f;
    }

    private void animate(AnimationState state, AnimationDefinition def, float ageInTicks) {
        state.updateTime(ageInTicks, 1.0F);
        state.ifStarted(s -> KeyframeAnimations.animate(
                name -> Optional.ofNullable(partsByName.get(name)),
                def,
                s.getAccumulatedTime(),
                1.0F,
                ANIM_CACHE
        ));
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    /** Draws the tendrils alone, where they are on the head. */
    public void renderTendrils(PoseStack poses, VertexConsumer buffer, int light, int overlay, float alpha) {
        poses.pushPose();
        this.root.translateAndRotate(poses);
        this.bone.translateAndRotate(poses);
        this.body.translateAndRotate(poses);
        this.head.translateAndRotate(poses);
        this.leftTendril.render(poses, buffer, light, overlay, 1.0F, 1.0F, 1.0F, alpha);
        this.rightTendril.render(poses, buffer, light, overlay, 1.0F, 1.0F, 1.0F, alpha);
        poses.popPose();
    }
}

package fr.frostbreker.wildupdate.client.model;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import fr.frostbreker.frostbackport.client.anim.AnimationDefinition;
import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.frostbackport.client.anim.KeyframeAnimations;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.math.vector.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class FrogModel extends EntityModel<FrogEntity> {
    private static final Vector3f ANIM_CACHE = new Vector3f();

    private final ModelRenderer root;
    private final ModelRenderer body;
    private final ModelRenderer head;
    private final ModelRenderer tongue;
    private final ModelRenderer croakingBody;
    private final Map<String, ModelRenderer> partsByName = new HashMap<>();
    private final Map<ModelRenderer, float[]> initialPoses = new HashMap<>();

    public FrogModel() {
        this.texWidth = 48;
        this.texHeight = 48;

        this.root = new ModelRenderer(this);
        this.root.setPos(0.0F, 24.0F, 0.0F);

        this.body = new ModelRenderer(this);
        this.body.setPos(0.0F, -2.0F, 4.0F);
        this.body.texOffs(3, 1).addBox(-3.5F, -2.0F, -8.0F, 7.0F, 3.0F, 9.0F, 0.0F);
        this.body.texOffs(23, 22).addBox(-3.5F, -1.0F, -8.0F, 7.0F, 0.0F, 9.0F, 0.0F);
        this.root.addChild(this.body);

        this.head = new ModelRenderer(this);
        this.head.setPos(0.0F, -2.0F, -1.0F);
        this.head.texOffs(23, 13).addBox(-3.5F, -1.0F, -7.0F, 7.0F, 0.0F, 9.0F, 0.0F);
        this.head.texOffs(0, 13).addBox(-3.5F, -2.0F, -7.0F, 7.0F, 3.0F, 9.0F, 0.0F);
        this.body.addChild(this.head);

        ModelRenderer eyes = new ModelRenderer(this);
        eyes.setPos(-0.5F, 0.0F, 2.0F);
        this.head.addChild(eyes);

        ModelRenderer rightEye = new ModelRenderer(this);
        rightEye.setPos(-1.5F, -3.0F, -6.5F);
        rightEye.texOffs(0, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F, 0.0F);
        eyes.addChild(rightEye);

        ModelRenderer leftEye = new ModelRenderer(this);
        leftEye.setPos(2.5F, -3.0F, -6.5F);
        leftEye.texOffs(0, 5).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F, 0.0F);
        eyes.addChild(leftEye);

        this.croakingBody = new ModelRenderer(this);
        this.croakingBody.setPos(0.0F, -1.0F, -5.0F);
        this.croakingBody.texOffs(26, 5).addBox(-3.5F, -0.1F, -2.9F, 7.0F, 2.0F, 3.0F, -0.1F);
        this.body.addChild(this.croakingBody);

        this.tongue = new ModelRenderer(this);
        this.tongue.setPos(0.0F, -1.01F, 1.0F);
        this.tongue.texOffs(17, 13).addBox(-2.0F, 0.0F, -7.1F, 4.0F, 0.0F, 7.0F, 0.0F);
        this.body.addChild(this.tongue);

        ModelRenderer leftArm = new ModelRenderer(this);
        leftArm.setPos(4.0F, -1.0F, -6.5F);
        leftArm.texOffs(0, 32).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 3.0F, 0.0F);
        this.body.addChild(leftArm);

        ModelRenderer leftHand = new ModelRenderer(this);
        leftHand.setPos(0.0F, 3.0F, -1.0F);
        leftHand.texOffs(18, 40).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F, 0.0F);
        leftArm.addChild(leftHand);

        ModelRenderer rightArm = new ModelRenderer(this);
        rightArm.setPos(-4.0F, -1.0F, -6.5F);
        rightArm.texOffs(0, 38).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 3.0F, 0.0F);
        this.body.addChild(rightArm);

        ModelRenderer rightHand = new ModelRenderer(this);
        rightHand.setPos(0.0F, 3.0F, 0.0F);
        rightHand.texOffs(2, 40).addBox(-4.0F, 0.01F, -5.0F, 8.0F, 0.0F, 8.0F, 0.0F);
        rightArm.addChild(rightHand);

        ModelRenderer leftLeg = new ModelRenderer(this);
        leftLeg.setPos(3.5F, -3.0F, 4.0F);
        leftLeg.texOffs(14, 25).addBox(-1.0F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F, 0.0F);
        this.root.addChild(leftLeg);

        ModelRenderer leftFoot = new ModelRenderer(this);
        leftFoot.setPos(2.0F, 3.0F, 0.0F);
        leftFoot.texOffs(2, 32).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F, 0.0F);
        leftLeg.addChild(leftFoot);

        ModelRenderer rightLeg = new ModelRenderer(this);
        rightLeg.setPos(-3.5F, -3.0F, 4.0F);
        rightLeg.texOffs(0, 25).addBox(-2.0F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F, 0.0F);
        this.root.addChild(rightLeg);

        ModelRenderer rightFoot = new ModelRenderer(this);
        rightFoot.setPos(-2.0F, 3.0F, 0.0F);
        rightFoot.texOffs(18, 32).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F, 0.0F);
        rightLeg.addChild(rightFoot);

        registerPart("root", this.root);
        registerPart("body", this.body);
        registerPart("head", this.head);
        registerPart("eyes", eyes);
        registerPart("croaking_body", this.croakingBody);
        registerPart("tongue", this.tongue);
        registerPart("left_arm", leftArm);
        registerPart("right_arm", rightArm);
        registerPart("left_leg", leftLeg);
        registerPart("right_leg", rightLeg);
    }

    private void registerPart(String name, ModelRenderer part) {
        partsByName.put(name, part);
        initialPoses.put(part, new float[]{part.x, part.y, part.z, part.xRot, part.yRot, part.zRot});
    }

    private void resetAllPoses() {
        for (Map.Entry<ModelRenderer, float[]> entry : initialPoses.entrySet()) {
            ModelRenderer p = entry.getKey();
            float[] v = entry.getValue();
            p.x = v[0];
            p.y = v[1];
            p.z = v[2];
            p.xRot = v[3];
            p.yRot = v[4];
            p.zRot = v[5];
        }
    }

    @Override
    public void setupAnim(FrogEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.resetAllPoses();
        float walkSpeed = Math.min((float) entity.getDeltaMovement().lengthSqr() * 200.0F, 8.0F);
        animate(entity.jumpAnimationState, FrogAnimations.FROG_JUMP, ageInTicks, 1.0F);
        animate(entity.croakAnimationState, FrogAnimations.FROG_CROAK, ageInTicks, 1.0F);
        animate(entity.tongueAnimationState, FrogAnimations.FROG_TONGUE, ageInTicks, 1.0F);
        animate(entity.walkAnimationState, FrogAnimations.FROG_WALK, ageInTicks, walkSpeed);
        animate(entity.swimAnimationState, FrogAnimations.FROG_SWIM, ageInTicks, 1.0F);
        animate(entity.swimIdleAnimationState, FrogAnimations.FROG_IDLE_WATER, ageInTicks, 1.0F);
        this.croakingBody.visible = entity.croakAnimationState.isStarted();
        this.tongue.visible = entity.tongueAnimationState.isStarted();
    }

    private void animate(AnimationState state, AnimationDefinition definition, float ageInTicks, float speed) {
        state.updateTime(ageInTicks, speed);
        state.ifStarted(s -> KeyframeAnimations.animate(
                name -> Optional.ofNullable(partsByName.get(name)),
                definition,
                s.getAccumulatedTime(),
                1.0F,
                ANIM_CACHE
        ));
    }

    @Override
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
        this.root.render(matrixStack, buffer, packedLight, packedOverlay, r, g, b, a);
    }
}

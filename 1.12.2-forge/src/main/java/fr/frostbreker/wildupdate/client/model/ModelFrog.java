package fr.frostbreker.wildupdate.client.model;

import fr.frostbreker.frostbackport.client.anim.AnimationDefinition;
import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.frostbackport.client.anim.KeyframeAnimations;
import fr.frostbreker.wildupdate.entity.EntityFrog;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

public class ModelFrog extends ModelBase {
    private static final float[] ANIM_CACHE = new float[3];

    private final ModelRenderer root;
    private final ModelRenderer body;
    private final ModelRenderer head;
    private final ModelRenderer tongue;
    private final ModelRenderer croakingBody;
    private final Map<String, ModelRenderer> partsByName = new HashMap<>();
    private final Map<ModelRenderer, float[]> initialPoses = new HashMap<>();

    public ModelFrog() {
        this.textureWidth = 48;
        this.textureHeight = 48;

        this.root = new ModelRenderer(this);
        this.root.setRotationPoint(0.0F, 24.0F, 0.0F);

        this.body = new ModelRenderer(this);
        this.body.setRotationPoint(0.0F, -2.0F, 4.0F);
        this.body.setTextureOffset(3, 1).addBox(-3.5F, -2.0F, -8.0F, 7, 3, 9);
        this.body.setTextureOffset(23, 22).addBox(-3.5F, -1.0F, -8.0F, 7, 0, 9);
        this.root.addChild(this.body);

        this.head = new ModelRenderer(this);
        this.head.setRotationPoint(0.0F, -2.0F, -1.0F);
        this.head.setTextureOffset(23, 13).addBox(-3.5F, -1.0F, -7.0F, 7, 0, 9);
        this.head.setTextureOffset(0, 13).addBox(-3.5F, -2.0F, -7.0F, 7, 3, 9);
        this.body.addChild(this.head);

        ModelRenderer eyes = new ModelRenderer(this);
        eyes.setRotationPoint(-0.5F, 0.0F, 2.0F);
        this.head.addChild(eyes);

        ModelRenderer rightEye = new ModelRenderer(this);
        rightEye.setRotationPoint(-1.5F, -3.0F, -6.5F);
        rightEye.setTextureOffset(0, 0).addBox(-1.5F, -1.0F, -1.5F, 3, 2, 3);
        eyes.addChild(rightEye);

        ModelRenderer leftEye = new ModelRenderer(this);
        leftEye.setRotationPoint(2.5F, -3.0F, -6.5F);
        leftEye.setTextureOffset(0, 5).addBox(-1.5F, -1.0F, -1.5F, 3, 2, 3);
        eyes.addChild(leftEye);

        this.croakingBody = new ModelRenderer(this);
        this.croakingBody.setRotationPoint(0.0F, -1.0F, -5.0F);
        this.croakingBody.setTextureOffset(26, 5).addBox(-3.5F, -0.1F, -2.9F, 7, 2, 3, -0.1F);
        this.body.addChild(this.croakingBody);

        this.tongue = new ModelRenderer(this);
        this.tongue.setRotationPoint(0.0F, -1.01F, 1.0F);
        this.tongue.setTextureOffset(17, 13).addBox(-2.0F, 0.0F, -7.1F, 4, 0, 7);
        this.body.addChild(this.tongue);

        ModelRenderer leftArm = new ModelRenderer(this);
        leftArm.setRotationPoint(4.0F, -1.0F, -6.5F);
        leftArm.setTextureOffset(0, 32).addBox(-1.0F, 0.0F, -1.0F, 2, 3, 3);
        this.body.addChild(leftArm);

        ModelRenderer leftHand = new ModelRenderer(this);
        leftHand.setRotationPoint(0.0F, 3.0F, -1.0F);
        leftHand.setTextureOffset(18, 40).addBox(-4.0F, 0.01F, -4.0F, 8, 0, 8);
        leftArm.addChild(leftHand);

        ModelRenderer rightArm = new ModelRenderer(this);
        rightArm.setRotationPoint(-4.0F, -1.0F, -6.5F);
        rightArm.setTextureOffset(0, 38).addBox(-1.0F, 0.0F, -1.0F, 2, 3, 3);
        this.body.addChild(rightArm);

        ModelRenderer rightHand = new ModelRenderer(this);
        rightHand.setRotationPoint(0.0F, 3.0F, 0.0F);
        rightHand.setTextureOffset(2, 40).addBox(-4.0F, 0.01F, -5.0F, 8, 0, 8);
        rightArm.addChild(rightHand);

        ModelRenderer leftLeg = new ModelRenderer(this);
        leftLeg.setRotationPoint(3.5F, -3.0F, 4.0F);
        leftLeg.setTextureOffset(14, 25).addBox(-1.0F, 0.0F, -2.0F, 3, 3, 4);
        this.root.addChild(leftLeg);

        ModelRenderer leftFoot = new ModelRenderer(this);
        leftFoot.setRotationPoint(2.0F, 3.0F, 0.0F);
        leftFoot.setTextureOffset(2, 32).addBox(-4.0F, 0.01F, -4.0F, 8, 0, 8);
        leftLeg.addChild(leftFoot);

        ModelRenderer rightLeg = new ModelRenderer(this);
        rightLeg.setRotationPoint(-3.5F, -3.0F, 4.0F);
        rightLeg.setTextureOffset(0, 25).addBox(-2.0F, 0.0F, -2.0F, 3, 3, 4);
        this.root.addChild(rightLeg);

        ModelRenderer rightFoot = new ModelRenderer(this);
        rightFoot.setRotationPoint(-2.0F, 3.0F, 0.0F);
        rightFoot.setTextureOffset(18, 32).addBox(-4.0F, 0.01F, -4.0F, 8, 0, 8);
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
        initialPoses.put(part, new float[]{part.rotationPointX, part.rotationPointY, part.rotationPointZ, part.rotateAngleX, part.rotateAngleY, part.rotateAngleZ});
    }

    private void resetAllPoses() {
        for (Map.Entry<ModelRenderer, float[]> entry : initialPoses.entrySet()) {
            ModelRenderer p = entry.getKey();
            float[] v = entry.getValue();
            p.rotationPointX = v[0];
            p.rotationPointY = v[1];
            p.rotationPointZ = v[2];
            p.rotateAngleX = v[3];
            p.rotateAngleY = v[4];
            p.rotateAngleZ = v[5];
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entityIn) {
        EntityFrog entity = (EntityFrog) entityIn;
        this.resetAllPoses();
        double dx = entity.posX - entity.prevPosX;
        double dz = entity.posZ - entity.prevPosZ;
        float walkSpeed = Math.min((float) (dx * dx + dz * dz) * 200.0F, 8.0F);
        animate(entity.jumpAnimationState, FrogAnimations.FROG_JUMP, ageInTicks, 1.0F);
        animate(entity.croakAnimationState, FrogAnimations.FROG_CROAK, ageInTicks, 1.0F);
        animate(entity.tongueAnimationState, FrogAnimations.FROG_TONGUE, ageInTicks, 1.0F);
        animate(entity.walkAnimationState, FrogAnimations.FROG_WALK, ageInTicks, walkSpeed);
        animate(entity.swimAnimationState, FrogAnimations.FROG_SWIM, ageInTicks, 1.0F);
        animate(entity.swimIdleAnimationState, FrogAnimations.FROG_IDLE_WATER, ageInTicks, 1.0F);
        this.croakingBody.showModel = entity.croakAnimationState.isStarted();
        this.tongue.showModel = entity.tongueAnimationState.isStarted();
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
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        this.root.render(scale);
    }
}

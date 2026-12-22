package fr.frostbreker.wildupdate.client.model;

import com.mojang.math.Vector3f;
import fr.frostbreker.frostbackport.client.anim.AnimationDefinition;
import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.frostbackport.client.anim.KeyframeAnimations;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.frog.FrogEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class FrogModel extends HierarchicalModel<FrogEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(WildUpdateMod.id("frog"), "main");

    private static final Vector3f ANIM_CACHE = new Vector3f();

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tongue;
    private final ModelPart croakingBody;
    private final Map<String, ModelPart> partsByName = new HashMap<>();
    private final Map<ModelPart, PartPose> initialPoses = new HashMap<>();

    public FrogModel(ModelPart rootPart) {
        this.root = rootPart.getChild("root");
        this.body = this.root.getChild("body");
        this.head = this.body.getChild("head");
        this.tongue = this.body.getChild("tongue");
        this.croakingBody = this.body.getChild("croaking_body");

        registerPart("root", this.root);
        registerPart("body", this.body);
        registerPart("head", this.head);
        registerPart("eyes", this.head.getChild("eyes"));
        registerPart("croaking_body", this.croakingBody);
        registerPart("tongue", this.tongue);
        registerPart("left_arm", this.body.getChild("left_arm"));
        registerPart("right_arm", this.body.getChild("right_arm"));
        registerPart("left_leg", this.root.getChild("left_leg"));
        registerPart("right_leg", this.root.getChild("right_leg"));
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
        PartDefinition rootDef = mesh.getRoot();
        PartDefinition root = rootDef.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(3, 1).addBox(-3.5F, -2.0F, -8.0F, 7.0F, 3.0F, 9.0F)
                        .texOffs(23, 22).addBox(-3.5F, -1.0F, -8.0F, 7.0F, 0.0F, 9.0F),
                PartPose.offset(0.0F, -2.0F, 4.0F));
        PartDefinition head = body.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(23, 13).addBox(-3.5F, -1.0F, -7.0F, 7.0F, 0.0F, 9.0F)
                        .texOffs(0, 13).addBox(-3.5F, -2.0F, -7.0F, 7.0F, 3.0F, 9.0F),
                PartPose.offset(0.0F, -2.0F, -1.0F));
        PartDefinition eyes = head.addOrReplaceChild("eyes", CubeListBuilder.create(), PartPose.offset(-0.5F, 0.0F, 2.0F));
        eyes.addOrReplaceChild("right_eye",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(-1.5F, -3.0F, -6.5F));
        eyes.addOrReplaceChild("left_eye",
                CubeListBuilder.create().texOffs(0, 5).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(2.5F, -3.0F, -6.5F));
        body.addOrReplaceChild("croaking_body",
                CubeListBuilder.create().texOffs(26, 5).addBox(-3.5F, -0.1F, -2.9F, 7.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, -1.0F, -5.0F));
        body.addOrReplaceChild("tongue",
                CubeListBuilder.create().texOffs(17, 13).addBox(-2.0F, 0.0F, -7.1F, 4.0F, 0.0F, 7.0F),
                PartPose.offset(0.0F, -1.01F, 1.0F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(0, 32).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 3.0F),
                PartPose.offset(4.0F, -1.0F, -6.5F));
        leftArm.addOrReplaceChild("left_hand",
                CubeListBuilder.create().texOffs(18, 40).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(0.0F, 3.0F, -1.0F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(0, 38).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 3.0F),
                PartPose.offset(-4.0F, -1.0F, -6.5F));
        rightArm.addOrReplaceChild("right_hand",
                CubeListBuilder.create().texOffs(2, 40).addBox(-4.0F, 0.01F, -5.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(0.0F, 3.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(14, 25).addBox(-1.0F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offset(3.5F, -3.0F, 4.0F));
        leftLeg.addOrReplaceChild("left_foot",
                CubeListBuilder.create().texOffs(2, 32).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(2.0F, 3.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 25).addBox(-2.0F, 0.0F, -2.0F, 3.0F, 3.0F, 4.0F),
                PartPose.offset(-3.5F, -3.0F, 4.0F));
        rightLeg.addOrReplaceChild("right_foot",
                CubeListBuilder.create().texOffs(18, 32).addBox(-4.0F, 0.01F, -4.0F, 8.0F, 0.0F, 8.0F),
                PartPose.offset(-2.0F, 3.0F, 0.0F));
        return LayerDefinition.create(mesh, 48, 48);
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
    public ModelPart root() {
        return this.root;
    }
}

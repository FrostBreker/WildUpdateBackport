package fr.frostbreker.wildupdate.client.model;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import fr.frostbreker.frostbackport.client.anim.AnimationDefinition;
import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.frostbackport.client.anim.KeyframeAnimations;
import fr.frostbreker.wildupdate.entity.warden.WardenEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class WardenModel extends EntityModel<WardenEntity> {
    private static final Vector3f ANIM_CACHE = new Vector3f();

    protected final ModelRenderer bone;
    protected final ModelRenderer body;
    protected final ModelRenderer head;
    protected final ModelRenderer rightTendril;
    protected final ModelRenderer leftTendril;
    protected final ModelRenderer leftLeg;
    protected final ModelRenderer leftArm;
    protected final ModelRenderer leftRibcage;
    protected final ModelRenderer rightArm;
    protected final ModelRenderer rightLeg;
    protected final ModelRenderer rightRibcage;

    private final Map<String, ModelRenderer> partsByName = new HashMap<>();
    private final Map<ModelRenderer, float[]> initialPoses = new HashMap<>();

    public WardenModel() {
        super(RenderType::entityCutoutNoCull);
        this.texWidth = 128;
        this.texHeight = 128;

        this.bone = new ModelRenderer(this);
        this.bone.setPos(0.0F, 24.0F, 0.0F);

        this.body = new ModelRenderer(this, 0, 0);
        this.body.setPos(0.0F, -21.0F, 0.0F);
        this.body.addBox(-9.0F, -13.0F, -4.0F, 18.0F, 21.0F, 11.0F, 0.0F);
        this.bone.addChild(this.body);

        this.rightRibcage = new ModelRenderer(this, 90, 11);
        this.rightRibcage.setPos(-7.0F, -2.0F, -4.0F);
        this.rightRibcage.addBox(-2.0F, -11.0F, -0.1F, 9.0F, 21.0F, 0.0F, 0.0F);
        this.body.addChild(this.rightRibcage);

        this.leftRibcage = new ModelRenderer(this, 90, 11);
        this.leftRibcage.mirror = true;
        this.leftRibcage.setPos(7.0F, -2.0F, -4.0F);
        this.leftRibcage.addBox(-7.0F, -11.0F, -0.1F, 9.0F, 21.0F, 0.0F, 0.0F);
        this.body.addChild(this.leftRibcage);

        this.head = new ModelRenderer(this, 0, 32);
        this.head.setPos(0.0F, -13.0F, 0.0F);
        this.head.addBox(-8.0F, -16.0F, -5.0F, 16.0F, 16.0F, 10.0F, 0.0F);
        this.body.addChild(this.head);

        this.rightTendril = new ModelRenderer(this, 52, 32);
        this.rightTendril.setPos(-8.0F, -12.0F, 0.0F);
        this.rightTendril.addBox(-16.0F, -13.0F, 0.0F, 16.0F, 16.0F, 0.0F, 0.0F);
        this.head.addChild(this.rightTendril);

        this.leftTendril = new ModelRenderer(this, 58, 0);
        this.leftTendril.setPos(8.0F, -12.0F, 0.0F);
        this.leftTendril.addBox(0.0F, -13.0F, 0.0F, 16.0F, 16.0F, 0.0F, 0.0F);
        this.head.addChild(this.leftTendril);

        this.rightArm = new ModelRenderer(this, 44, 50);
        this.rightArm.setPos(-13.0F, -13.0F, 1.0F);
        this.rightArm.addBox(-4.0F, 0.0F, -4.0F, 8.0F, 28.0F, 8.0F, 0.0F);
        this.body.addChild(this.rightArm);

        this.leftArm = new ModelRenderer(this, 0, 58);
        this.leftArm.setPos(13.0F, -13.0F, 1.0F);
        this.leftArm.addBox(-4.0F, 0.0F, -4.0F, 8.0F, 28.0F, 8.0F, 0.0F);
        this.body.addChild(this.leftArm);

        this.rightLeg = new ModelRenderer(this, 76, 48);
        this.rightLeg.setPos(-5.9F, -13.0F, 0.0F);
        this.rightLeg.addBox(-3.1F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F, 0.0F);
        this.bone.addChild(this.rightLeg);

        this.leftLeg = new ModelRenderer(this, 76, 76);
        this.leftLeg.setPos(5.9F, -13.0F, 0.0F);
        this.leftLeg.addBox(-2.9F, 0.0F, -3.0F, 6.0F, 13.0F, 6.0F, 0.0F);
        this.bone.addChild(this.leftLeg);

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
        float cos = MathHelper.cos(t);
        float sin = MathHelper.sin(t);
        this.head.zRot += 0.06F * cos;
        this.head.xRot += 0.06F * sin;
        this.body.zRot += 0.025F * sin;
        this.body.xRot += 0.025F * cos;
    }

    private void animateWalk(float limbSwing, float limbSwingAmount) {
        float f = Math.min(0.5F, 3.0F * limbSwingAmount);
        float f1 = limbSwing * 0.8662F;
        float f2 = MathHelper.cos(f1);
        float f3 = MathHelper.sin(f1);
        float f4 = Math.min(0.35F, f);
        this.head.zRot += 0.3F * f3 * f;
        this.head.xRot += 1.2F * MathHelper.cos(f1 + ((float) Math.PI / 2F)) * f4;
        this.body.zRot = 0.1F * f3 * f;
        this.body.xRot = 1.0F * f2 * f4;
        this.leftLeg.xRot = 1.0F * f2 * f;
        this.rightLeg.xRot = 1.0F * MathHelper.cos(f1 + (float) Math.PI) * f;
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
    public void renderToBuffer(MatrixStack matrixStack, IVertexBuilder buffer, int packedLight, int packedOverlay, float r, float g, float b, float a) {
        this.bone.render(matrixStack, buffer, packedLight, packedOverlay, r, g, b, a);
    }

    /** Draws the tendrils alone, where they are on the head. */
    public void renderTendrils(MatrixStack poses, IVertexBuilder buffer, int light, int overlay, float alpha) {
        poses.pushPose();
        this.bone.translateAndRotate(poses);
        this.body.translateAndRotate(poses);
        this.head.translateAndRotate(poses);
        this.leftTendril.render(poses, buffer, light, overlay, 1.0F, 1.0F, 1.0F, alpha);
        this.rightTendril.render(poses, buffer, light, overlay, 1.0F, 1.0F, 1.0F, alpha);
        poses.popPose();
    }
}

package fr.frostbreker.wildupdate.client.model;

import net.minecraft.client.renderer.GlStateManager;
import fr.frostbreker.frostbackport.client.anim.AnimationDefinition;
import fr.frostbreker.frostbackport.client.anim.AnimationState;
import fr.frostbreker.frostbackport.client.anim.KeyframeAnimations;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

public class ModelWarden extends ModelBase {
    private static final float[] ANIM_CACHE = new float[3];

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

    public ModelWarden() {
        this.textureWidth = 128;
        this.textureHeight = 128;

        this.bone = new ModelRenderer(this);
        this.bone.setRotationPoint(0.0F, 24.0F, 0.0F);

        this.body = new ModelRenderer(this, 0, 0);
        this.body.setRotationPoint(0.0F, -21.0F, 0.0F);
        this.body.addBox(-9.0F, -13.0F, -4.0F, 18, 21, 11);
        this.bone.addChild(this.body);

        this.rightRibcage = new ModelRenderer(this, 90, 11);
        this.rightRibcage.setRotationPoint(-7.0F, -2.0F, -4.0F);
        this.rightRibcage.addBox(-2.0F, -11.0F, -0.1F, 9, 21, 0);
        this.body.addChild(this.rightRibcage);

        this.leftRibcage = new ModelRenderer(this, 90, 11);
        this.leftRibcage.mirror = true;
        this.leftRibcage.setRotationPoint(7.0F, -2.0F, -4.0F);
        this.leftRibcage.addBox(-7.0F, -11.0F, -0.1F, 9, 21, 0);
        this.body.addChild(this.leftRibcage);

        this.head = new ModelRenderer(this, 0, 32);
        this.head.setRotationPoint(0.0F, -13.0F, 0.0F);
        this.head.addBox(-8.0F, -16.0F, -5.0F, 16, 16, 10);
        this.body.addChild(this.head);

        this.rightTendril = new ModelRenderer(this, 52, 32);
        this.rightTendril.setRotationPoint(-8.0F, -12.0F, 0.0F);
        this.rightTendril.addBox(-16.0F, -13.0F, 0.0F, 16, 16, 0);
        this.head.addChild(this.rightTendril);

        this.leftTendril = new ModelRenderer(this, 58, 0);
        this.leftTendril.setRotationPoint(8.0F, -12.0F, 0.0F);
        this.leftTendril.addBox(0.0F, -13.0F, 0.0F, 16, 16, 0);
        this.head.addChild(this.leftTendril);

        this.rightArm = new ModelRenderer(this, 44, 50);
        this.rightArm.setRotationPoint(-13.0F, -13.0F, 1.0F);
        this.rightArm.addBox(-4.0F, 0.0F, -4.0F, 8, 28, 8);
        this.body.addChild(this.rightArm);

        this.leftArm = new ModelRenderer(this, 0, 58);
        this.leftArm.setRotationPoint(13.0F, -13.0F, 1.0F);
        this.leftArm.addBox(-4.0F, 0.0F, -4.0F, 8, 28, 8);
        this.body.addChild(this.leftArm);

        this.rightLeg = new ModelRenderer(this, 76, 48);
        this.rightLeg.setRotationPoint(-5.9F, -13.0F, 0.0F);
        this.rightLeg.addBox(-3.1F, 0.0F, -3.0F, 6, 13, 6);
        this.bone.addChild(this.rightLeg);

        this.leftLeg = new ModelRenderer(this, 76, 76);
        this.leftLeg.setRotationPoint(5.9F, -13.0F, 0.0F);
        this.leftLeg.addBox(-2.9F, 0.0F, -3.0F, 6, 13, 6);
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
        EntityWarden entity = (EntityWarden) entityIn;
        this.resetAllPoses();
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        this.head.rotateAngleX = headPitch * ((float) Math.PI / 180F);
        this.head.rotateAngleY = netHeadYaw * ((float) Math.PI / 180F);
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
        this.head.rotateAngleZ += 0.06F * cos;
        this.head.rotateAngleX += 0.06F * sin;
        this.body.rotateAngleZ += 0.025F * sin;
        this.body.rotateAngleX += 0.025F * cos;
    }

    private void animateWalk(float limbSwing, float limbSwingAmount) {
        float f = Math.min(0.5F, 3.0F * limbSwingAmount);
        float f1 = limbSwing * 0.8662F;
        float f2 = MathHelper.cos(f1);
        float f3 = MathHelper.sin(f1);
        float f4 = Math.min(0.35F, f);
        this.head.rotateAngleZ += 0.3F * f3 * f;
        this.head.rotateAngleX += 1.2F * MathHelper.cos(f1 + ((float) Math.PI / 2F)) * f4;
        this.body.rotateAngleZ = 0.1F * f3 * f;
        this.body.rotateAngleX = 1.0F * f2 * f4;
        this.leftLeg.rotateAngleX = 1.0F * f2 * f;
        this.rightLeg.rotateAngleX = 1.0F * MathHelper.cos(f1 + (float) Math.PI) * f;
        this.leftArm.rotateAngleX = -(0.8F * f2 * f);
        this.leftArm.rotateAngleZ = 0.0F;
        this.rightArm.rotateAngleX = -(0.8F * f3 * f);
        this.rightArm.rotateAngleZ = 0.0F;
    }

    private void animateTendrils(EntityWarden entity, float ageInTicks, float partialTick) {
        float f = entity.getTendrilAnimation(partialTick) * (float) (Math.cos((double) ageInTicks * 2.25D) * Math.PI * 0.1D);
        this.leftTendril.rotateAngleX = f;
        this.rightTendril.rotateAngleX = -f;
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
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        this.bone.render(scale);
    }

    /** Draws the tendrils alone, where the last rendering left them on the head. */
    public void renderTendrils(float scale) {
        GlStateManager.pushMatrix();
        this.bone.postRender(scale);
        this.body.postRender(scale);
        this.head.postRender(scale);
        this.leftTendril.render(scale);
        this.rightTendril.render(scale);
        GlStateManager.popMatrix();
    }
}

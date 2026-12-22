package fr.frostbreker.wildupdate.client.model;

import com.google.common.collect.ImmutableList;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.frog.TadpoleEntity;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class TadpoleModel extends AgeableListModel<TadpoleEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(WildUpdateMod.id("tadpole"), "main");

    private final ModelPart root;
    private final ModelPart tail;

    public TadpoleModel(ModelPart root) {
        super(true, 8.0F, 3.35F);
        this.root = root;
        this.tail = root.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(0.0F, 22.0F, -3.0F));
        root.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -1.0F, 0.0F, 0.0F, 2.0F, 7.0F),
                PartPose.offset(0.0F, 22.0F, 0.0F));
        return LayerDefinition.create(mesh, 16, 16);
    }

    @Override
    protected Iterable<ModelPart> headParts() {
        return ImmutableList.of(this.root);
    }

    @Override
    protected Iterable<ModelPart> bodyParts() {
        return ImmutableList.of(this.tail);
    }

    @Override
    public void setupAnim(TadpoleEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float factor = entity.isInWater() ? 1.0F : 1.5F;
        this.tail.yRot = -factor * 0.25F * Mth.sin(0.3F * ageInTicks);
    }
}

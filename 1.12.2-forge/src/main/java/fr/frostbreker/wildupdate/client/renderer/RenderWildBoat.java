package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.EntityWildBoat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBoat;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderBoat;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.ResourceLocation;

/** Boat of any 1.19 wood, with the chest of the chest boat drawn on top of the vanilla boat model. */
public class RenderWildBoat extends RenderBoat {
    public RenderWildBoat(RenderManager manager, boolean hasChest) {
        super(manager);
        if (hasChest) {
            this.modelBoat = new ModelChestBoat();
        }
    }

    private static String wood(Entity entity) {
        return entity instanceof EntityWildBoat ? ((EntityWildBoat) entity).getWildWoodType() : "mangrove";
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityBoat entity) {
        String wood = wood(entity);
        return "mangrove".equals(wood)
                ? WildUpdateMod.id("textures/entity/boat/mangrove.png")
                : new ResourceLocation("textures/entity/boat/boat_" + wood.replace("_", "") + ".png");
    }

    private static class ModelChestBoat extends ModelBoat {
        private final ModelRenderer[] chest = {
                part(0, 76, 12, 8, 12, -2.0F, -5.0F, -6.0F),
                part(0, 59, 12, 4, 12, -2.0F, -9.0F, -6.0F),
                part(0, 59, 2, 4, 1, -1.0F, -6.0F, -1.0F)
        };

        private ModelRenderer part(int u, int v, int w, int h, int d, float x, float y, float z) {
            ModelRenderer part = new ModelRenderer(this, u, v).setTextureSize(128, 128);
            part.addBox(0.0F, 0.0F, 0.0F, w, h, d);
            part.setRotationPoint(x, y, z);
            part.rotateAngleY = (float) -Math.PI / 2.0F;
            return part;
        }

        @Override
        public void render(Entity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, float scale) {
            super.render(entity, limbSwing, limbSwingAmount, age, yaw, pitch, scale);
            // The chest is in the lower half of the 128x128 chest boat texture. ModelBoat.render leaves its 90 degree turn on.
            Minecraft.getMinecraft().getTextureManager().bindTexture(
                    WildUpdateMod.id("textures/entity/chest_boat/" + wood(entity) + ".png"));
            for (ModelRenderer part : this.chest) {
                part.render(scale);
            }
        }
    }
}

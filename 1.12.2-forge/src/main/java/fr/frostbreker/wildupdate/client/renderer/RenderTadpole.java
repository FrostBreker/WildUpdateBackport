package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.ModelTadpole;
import fr.frostbreker.wildupdate.entity.EntityTadpole;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public class RenderTadpole extends RenderLiving<EntityTadpole> {
    private static final ResourceLocation TEX = WildUpdateMod.id("textures/entity/tadpole/tadpole.png");

    public RenderTadpole(RenderManager manager) {
        super(manager, new ModelTadpole(), 0.14F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityTadpole entity) {
        return TEX;
    }
}

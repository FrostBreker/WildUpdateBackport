package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.ModelAllay;
import fr.frostbreker.wildupdate.entity.EntityAllay;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public class RenderAllay extends RenderLiving<EntityAllay> {
    private static final ResourceLocation TEX = WildUpdateMod.id("textures/entity/allay/allay.png");

    public RenderAllay(RenderManager manager) {
        super(manager, new ModelAllay(), 0.4F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityAllay entity) {
        return TEX;
    }
}

package fr.frostbreker.wildupdate.client.renderer;

import fr.frostbreker.wildupdate.client.model.ModelFrog;
import fr.frostbreker.wildupdate.entity.EntityFrog;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;

public class RenderFrog extends RenderLiving<EntityFrog> {
    public RenderFrog(RenderManager manager) {
        super(manager, new ModelFrog(), 0.3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityFrog entity) {
        return entity.getVariant().getTexture();
    }
}

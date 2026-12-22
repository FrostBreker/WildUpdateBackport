package fr.frostbreker.wildupdate.client.renderer;

import com.mojang.datafixers.util.Pair;
import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.client.model.WildChestBoatModel;
import fr.frostbreker.wildupdate.entity.WildBoatEntity;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;

import java.util.HashMap;
import java.util.Map;

public class WildBoatRenderer extends BoatRenderer {
    private final Map<String, Pair<ResourceLocation, BoatModel>> models = new HashMap<>();
    private final BoatModel defaultModel;
    private final boolean hasChest;

    public WildBoatRenderer(EntityRendererProvider.Context context, boolean hasChest) {
        super(context);
        this.hasChest = hasChest;
        this.defaultModel = hasChest
                ? new WildChestBoatModel(context.bakeLayer(WildChestBoatModel.CHEST_BOAT_LAYER))
                : new BoatModel(context.bakeLayer(ModelLayers.createBoatModelName(Boat.Type.OAK)));

        String folder = hasChest ? "textures/entity/chest_boat/" : "textures/entity/boat/";
        for (String wood : new String[]{"oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove"}) {
            ResourceLocation tex = hasChest || "mangrove".equals(wood)
                    ? WildUpdateMod.id(folder + wood + ".png")
                    : new ResourceLocation("minecraft", folder + wood + ".png");
            this.models.put(wood, Pair.of(tex, this.defaultModel));
        }
    }

    @Override
    public Pair<ResourceLocation, BoatModel> getModelWithLocation(Boat boat) {
        if (boat instanceof WildBoatEntity wildBoat) {
            return this.models.getOrDefault(wildBoat.getWildWoodType(), this.models.get("mangrove"));
        }
        return this.models.get("mangrove");
    }
}

package fr.frostbreker.wildupdate.init;

import fr.frostbreker.wildupdate.WildUpdateMod;
import fr.frostbreker.wildupdate.entity.EntityAllay;
import fr.frostbreker.wildupdate.entity.EntityFrog;
import fr.frostbreker.wildupdate.entity.EntityTadpole;
import fr.frostbreker.wildupdate.entity.EntityWarden;
import fr.frostbreker.wildupdate.entity.EntityWildBoat;
import fr.frostbreker.wildupdate.entity.EntityWildChestBoat;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraftforge.fml.common.registry.EntityRegistry;

public final class ModEntities {
    private static int nextId = 0;

    public static void register() {
        EntityRegistry.registerModEntity(WildUpdateMod.id("boat"), EntityWildBoat.class, "wildupdate.boat", nextId++, WildUpdateMod.instance, 80, 3, true);
        EntityRegistry.registerModEntity(WildUpdateMod.id("chest_boat"), EntityWildChestBoat.class, "wildupdate.chest_boat", nextId++, WildUpdateMod.instance, 80, 3, true);
        EntityRegistry.registerModEntity(WildUpdateMod.id("frog"), EntityFrog.class, "wildupdate.frog", nextId++, WildUpdateMod.instance, 64, 3, true, 13661252, 16762748);
        EntityRegistry.registerModEntity(WildUpdateMod.id("tadpole"), EntityTadpole.class, "wildupdate.tadpole", nextId++, WildUpdateMod.instance, 64, 3, true, 7164733, 1444352);
        EntityRegistry.registerModEntity(WildUpdateMod.id("allay"), EntityAllay.class, "wildupdate.allay", nextId++, WildUpdateMod.instance, 64, 2, true, 56063, 44543);
        EntityRegistry.registerModEntity(WildUpdateMod.id("warden"), EntityWarden.class, "wildupdate.warden", nextId++, WildUpdateMod.instance, 80, 3, true, 1001033, 3790560);
        EntityRegistry.addSpawn(EntityFrog.class, 10, 2, 5, EnumCreatureType.CREATURE, Biomes.SWAMPLAND);
    }

    private ModEntities() {
    }
}

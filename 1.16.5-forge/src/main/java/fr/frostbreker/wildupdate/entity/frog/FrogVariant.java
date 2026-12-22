package fr.frostbreker.wildupdate.entity.frog;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;

public enum FrogVariant {
    TEMPERATE(0, "temperate", WildUpdateMod.id("textures/entity/frog/temperate_frog.png")),
    WARM(1, "warm", WildUpdateMod.id("textures/entity/frog/warm_frog.png")),
    COLD(2, "cold", WildUpdateMod.id("textures/entity/frog/cold_frog.png"));

    private final int id;
    private final String name;
    private final ResourceLocation texture;

    FrogVariant(int id, String name, ResourceLocation texture) {
        this.id = id;
        this.name = name;
        this.texture = texture;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ResourceLocation getTexture() {
        return texture;
    }

    public static FrogVariant byId(int id) {
        switch (id) {
            case 1:
                return WARM;
            case 2:
                return COLD;
            default:
                return TEMPERATE;
        }
    }

    public static FrogVariant byName(String name) {
        if (name != null) {
            String path = name.contains(":") ? name.substring(name.indexOf(':') + 1) : name;
            for (FrogVariant v : values()) {
                if (v.name.equals(path)) {
                    return v;
                }
            }
        }
        return TEMPERATE;
    }

    public static FrogVariant fromBiome(Biome biome) {
        if (biome == null) {
            return TEMPERATE;
        }
        ResourceLocation keyLoc = biome.getRegistryName();
        if (keyLoc != null) {
            String path = keyLoc.getPath();
            if ("mangrove_swamp".equals(path)) {
                return WARM;
            }
            if ("deep_dark".equals(path)) {
                return COLD;
            }
            RegistryKey<Biome> key = RegistryKey.create(Registry.BIOME_REGISTRY, keyLoc);
            if (BiomeDictionary.hasType(key, BiomeDictionary.Type.SNOWY)
                    || BiomeDictionary.hasType(key, BiomeDictionary.Type.COLD)
                    || BiomeDictionary.hasType(key, BiomeDictionary.Type.END)) {
                return COLD;
            }
            if (BiomeDictionary.hasType(key, BiomeDictionary.Type.HOT)
                    || BiomeDictionary.hasType(key, BiomeDictionary.Type.JUNGLE)
                    || BiomeDictionary.hasType(key, BiomeDictionary.Type.SAVANNA)
                    || BiomeDictionary.hasType(key, BiomeDictionary.Type.MESA)
                    || BiomeDictionary.hasType(key, BiomeDictionary.Type.NETHER)) {
                return WARM;
            }
        }
        float temp = biome.getBaseTemperature();
        if (temp <= 0.15F) {
            return COLD;
        }
        if (temp >= 1.0F) {
            return WARM;
        }
        return TEMPERATE;
    }
}

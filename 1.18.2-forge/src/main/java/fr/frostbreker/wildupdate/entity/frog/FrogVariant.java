package fr.frostbreker.wildupdate.entity.frog;

import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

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
        return switch (id) {
            case 1 -> WARM;
            case 2 -> COLD;
            default -> TEMPERATE;
        };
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

    public static FrogVariant fromBiome(Holder<Biome> biomeHolder) {
        // Cold biomes (vanilla 1.19 #spawns_cold_variant_frogs)
        if (biomeHolder.is(Biomes.SNOWY_PLAINS) || biomeHolder.is(Biomes.ICE_SPIKES)
                || biomeHolder.is(Biomes.FROZEN_PEAKS) || biomeHolder.is(Biomes.JAGGED_PEAKS)
                || biomeHolder.is(Biomes.SNOWY_SLOPES) || biomeHolder.is(Biomes.FROZEN_OCEAN)
                || biomeHolder.is(Biomes.DEEP_FROZEN_OCEAN) || biomeHolder.is(Biomes.GROVE)
                || biomeHolder.is(Biomes.FROZEN_RIVER) || biomeHolder.is(Biomes.SNOWY_TAIGA)
                || biomeHolder.is(Biomes.SNOWY_BEACH) || biomeHolder.is(Biomes.THE_END)
                || biomeHolder.is(Biomes.END_HIGHLANDS) || biomeHolder.is(Biomes.END_MIDLANDS)
                || biomeHolder.is(Biomes.SMALL_END_ISLANDS) || biomeHolder.is(Biomes.END_BARRENS)
                || biomeHolder.unwrapKey().map(k -> k.location().getPath().equals("deep_dark")).orElse(false)) {
            return COLD;
        }
        // Warm biomes (vanilla 1.19 #spawns_warm_variant_frogs)
        if (biomeHolder.is(Biomes.DESERT) || biomeHolder.is(Biomes.WARM_OCEAN)
                || biomeHolder.is(BiomeTags.IS_JUNGLE) || biomeHolder.is(Biomes.SAVANNA)
                || biomeHolder.is(Biomes.SAVANNA_PLATEAU) || biomeHolder.is(Biomes.WINDSWEPT_SAVANNA)
                || biomeHolder.is(BiomeTags.IS_NETHER) || biomeHolder.is(BiomeTags.IS_BADLANDS)
                || biomeHolder.unwrapKey().map(k -> k.location().getPath().equals("mangrove_swamp")).orElse(false)) {
            return WARM;
        }
        return TEMPERATE;
    }
}

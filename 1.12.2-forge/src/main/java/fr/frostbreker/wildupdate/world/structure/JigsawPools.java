package fr.frostbreker.wildupdate.world.structure;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.frostbreker.wildupdate.WildUpdateMod;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** The lists of parts that can follow each other in a jigsaw building. */
public final class JigsawPools {
    /** A part of a pool; a part without a template ends the building there, a part without a processor is a patch of sculk. */
    public static final class Element {
        public final StructureTemplate template;
        public final PlacedPiece.Processor processor;

        private Element(StructureTemplate template, PlacedPiece.Processor processor) {
            this.template = template;
            this.processor = processor;
        }
    }

    /** Replaces some of the blocks of one kind by another. */
    private static final class Rule {
        private final Block from;
        private final float chance;
        private final IBlockState to;

        private Rule(JsonObject json) {
            this.from = block(json.get("from").getAsString());
            this.chance = json.get("chance").getAsFloat();
            this.to = block(json.get("to").getAsString()).getDefaultState();
        }

        private static Block block(String name) {
            return Block.REGISTRY.getObject(new ResourceLocation(name));
        }
    }

    private final Map<String, List<Element>> pools = new HashMap<>();
    private final Map<String, PlacedPiece.Processor> processors = new HashMap<>();

    /** @param file the JSON file in {@code assets/wildupdate/structures} */
    public JigsawPools(String file) {
        try (InputStream in = JigsawPools.class.getResourceAsStream("/assets/" + WildUpdateMod.MOD_ID + "/structures/" + file);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject json = new JsonParser().parse(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("processors").entrySet()) {
                this.processors.put(entry.getKey(), readProcessor(entry.getValue().getAsJsonObject()));
            }
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("pools").entrySet()) {
                this.pools.put(entry.getKey(), this.readPool(entry.getValue().getAsJsonArray()));
            }
        } catch (IOException e) {
            WildUpdateMod.LOGGER.error("Unreadable structure pools {}", file, e);
        }
    }

    private static PlacedPiece.Processor readProcessor(JsonObject json) {
        float integrity = json.get("integrity").getAsFloat();
        List<Rule> rules = new ArrayList<>();
        json.getAsJsonArray("rules").forEach(rule -> rules.add(new Rule(rule.getAsJsonObject())));
        return (world, pos, state, random) -> {
            if (random.nextFloat() > integrity) {
                return null;
            }
            for (Rule rule : rules) {
                if (state.getBlock() == rule.from && random.nextFloat() < rule.chance) {
                    return rule.to;
                }
            }
            return state;
        };
    }

    private List<Element> readPool(JsonArray json) {
        List<Element> elements = new ArrayList<>();
        for (JsonElement entry : json) {
            JsonObject object = entry.getAsJsonObject();
            Element element = object.has("feature") ? new Element(StructureTemplate.feature(), null)
                    : !object.has("piece") ? new Element(null, null)
                    : new Element(StructureTemplate.get(object.get("piece").getAsString()), this.processors.get(object.get("processors").getAsString()));
            for (int i = object.get("weight").getAsInt(); i > 0; i--) {
                elements.add(element);
            }
        }
        return elements;
    }

    /** The parts of the pool in a random order; an unknown pool has none. */
    public List<Element> shuffled(String pool, Random random) {
        List<Element> elements = new ArrayList<>(this.pools.getOrDefault(pool, Collections.emptyList()));
        Collections.shuffle(elements, random);
        return elements;
    }
}

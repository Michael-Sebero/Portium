package com.michaelsebero.portium.world.gen.jigsaw;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.michaelsebero.portium.Portium;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Element;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Empty;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Feature;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.ListElement;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Named;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Pool;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Processor;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Projection;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.Single;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawPools.StateValue;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 1.19 and 1.20's jigsaw data, kept as JSON (template pools and processor lists under {@code worldgen/}) rather than as
 * code: ancient cities and trail ruins. Read into {@link JigsawPools}' shapes, processors in the kinds
 * {@link JigsawProcessors} runs (1.16's obfuscated names for the ones both have; {@code protected} and {@code capped} for
 * 1.18's ProtectedBlockProcessor and 1.20's CappedProcessor).
 */
final class Pools120 {

    /** The pools fetched from 1.20.1 (each file under template_pool/), and the processor lists they name. */
    static final String[] POOLS = {"ancient_city/city/entrance", "ancient_city/city_center", "ancient_city/city_center/walls", "ancient_city/sculk",
            "ancient_city/structures", "ancient_city/walls", "ancient_city/walls/no_corners", "trail_ruins/buildings", "trail_ruins/buildings/grouped",
            "trail_ruins/decor", "trail_ruins/roads", "trail_ruins/tower", "trail_ruins/tower/additions", "trail_ruins/tower/tower_top",
            "village/desert/camel"};
    /** 1.16 pools that changed by 1.20.1: used instead of 1.16's in 1.20.1 worlds. */
    static final String[] CHANGED_POOLS = {"pillager_outpost/features", "village/desert/town_centers"};
    /**
     * Templates named by a changed pool are 1.20.1's, which may differ from 1.16's of the same name (1.20's desert town
     * centres have a jigsaw for the camel): they're named with this prefix and kept apart (JigsawData.TEMPLATE_120_DIR).
     */
    static final String V120 = "v120/";
    static final String[] PROCESSOR_LISTS = {"ancient_city_generic_degradation", "ancient_city_start_degradation", "ancient_city_walls_degradation",
            "trail_ruins_houses_archaeology", "trail_ruins_roads_archaeology", "trail_ruins_tower_top_archaeology"};

    private Pools120() {}

    /** Reads what's there into the pools; the templates the pools name (for fetching). */
    static Set<String> read(File dir, JigsawPools pools) {
        Set<String> templates = new LinkedHashSet<>();
        for (String name : PROCESSOR_LISTS) {
            JsonObject json = json(new File(dir, "processor_list/" + name + ".json"));
            if (json != null) pools.addProcessorList(name, processorList(json));
        }
        int read = 0;
        List<String> names = new ArrayList<>(java.util.Arrays.asList(POOLS));
        names.addAll(java.util.Arrays.asList(CHANGED_POOLS));
        for (String name : names) {
            boolean changed = java.util.Arrays.asList(CHANGED_POOLS).contains(name);
            JsonObject json = json(new File(dir, "template_pool/" + name + ".json"));
            if (json == null) continue;
            List<Element> elements = new ArrayList<>();
            for (JsonElement entry : json.getAsJsonArray("elements")) {
                JsonObject object = entry.getAsJsonObject();
                Element element = element(object.getAsJsonObject("element"), pools, templates, changed ? V120 : "");
                int weight = object.has("weight") ? object.get("weight").getAsInt() : 1;
                for (int i = 0; i < weight; i++) elements.add(element);
            }
            String fallback = json.has("fallback") ? strip(json.get("fallback").getAsString()) : "empty";
            Pool pool = new Pool(name, fallback, elements, Projection.RIGID);
            if (changed) pools.addPool120(pool);
            else pools.addPool(pool);
            read++;
        }
        if (read > 0) Portium.LOGGER.info("1.20.1 jigsaw pools: {} of {} read, {} templates", read, names.size(), templates.size());
        return templates;
    }

    @Nullable
    private static JsonObject json(File file) {
        if (!file.isFile()) return null;
        try (Reader reader = new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            Portium.LOGGER.error("Couldn't read {}", file, e);
            return null;
        }
    }

    static String strip(String name) {
        if (name.startsWith("#")) name = name.substring(1);
        return name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name;
    }

    private static Element element(JsonObject json, JigsawPools pools, Set<String> templates, String prefix) {
        String type = strip(json.get("element_type").getAsString());
        Element element;
        switch (type) {
            case "single_pool_element":
            case "legacy_single_pool_element": {
                String template = prefix + strip(json.get("location").getAsString());
                templates.add(template);
                element = new Single(template, processorsName(json.get("processors"), pools, template), type.startsWith("legacy"));
                break;
            }
            case "list_pool_element": {
                List<Element> children = new ArrayList<>();
                for (JsonElement child : json.getAsJsonArray("elements")) children.add(element(child.getAsJsonObject(), pools, templates, prefix));
                element = new ListElement(children);
                break;
            }
            case "feature_pool_element":
                element = new Feature(strip(json.get("feature").getAsString()));
                break;
            default:
                element = new Empty();
                break;
        }
        if (json.has("projection") && "terrain_matching".equals(json.get("projection").getAsString())) element.projection = Projection.TERRAIN_MATCHING;
        return element;
    }

    /** A pool element's processors: a list's name, or an inline list (registered under the template's name). */
    private static String processorsName(@Nullable JsonElement json, JigsawPools pools, String template) {
        if (json == null) return "empty";
        if (json.isJsonPrimitive()) return strip(json.getAsString());
        JsonObject object = json.getAsJsonObject();
        if (!object.has("processors") || object.getAsJsonArray("processors").size() == 0) return "empty";
        String name = "inline/" + template;
        pools.addProcessorList(name, processorList(object));
        return name;
    }

    private static List<Processor> processorList(JsonObject json) {
        List<Processor> processors = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray("processors")) {
            Processor processor = processor(element.getAsJsonObject());
            if (processor != null) processors.add(processor);
        }
        return processors;
    }

    @Nullable
    private static Processor processor(JsonObject json) {
        switch (strip(json.get("processor_type").getAsString())) {
            case "rule": {
                List<Object> rules = new ArrayList<>();
                for (JsonElement rule : json.getAsJsonArray("rules")) rules.add(rule(rule.getAsJsonObject()));
                return new Processor("cst", Collections.singletonList(rules));
            }
            case "block_rot": {
                Named rottable = json.has("rottable_blocks") ? new Named(strip(json.get("rottable_blocks").getAsString()), null) : null;
                return new Processor("csg", Arrays.asList(json.get("integrity").getAsFloat(), rottable));
            }
            case "protected_blocks":
                return new Processor("protected", Collections.singletonList(new Named(strip(json.get("value").getAsString()), null)));
            case "capped": {
                Processor delegate = processor(json.getAsJsonObject("delegate"));
                if (delegate == null) return null;
                int limit = json.get("limit").isJsonPrimitive() ? json.get("limit").getAsInt() : 1;
                return new Processor("capped", Arrays.asList(limit, delegate));
            }
            default:
                Portium.LOGGER.warn("1.20.1 jigsaw processor {} isn't supported; skipped", json.get("processor_type"));
                return null;
        }
    }

    /** A rule: [input test, location test, output state] (1.16's ProcessorRule, "csq"). */
    private static Processor rule(JsonObject json) {
        StateValue output = state(json.getAsJsonObject("output_state"));
        if (json.has("block_entity_modifier")) {
            JsonObject modifier = json.getAsJsonObject("block_entity_modifier");
            if ("append_loot".equals(strip(modifier.get("type").getAsString()))) output.lootTable = modifier.get("loot_table").getAsString();
        }
        return new Processor("csq", Arrays.asList(test(json.getAsJsonObject("input_predicate")), test(json.getAsJsonObject("location_predicate")), output));
    }

    private static Processor test(JsonObject json) {
        switch (strip(json.get("predicate_type").getAsString())) {
            case "block_match":
                return new Processor("csf", Collections.singletonList(new Named(strip(json.get("block").getAsString()), null)));
            case "random_block_match":
                return new Processor("csr", Arrays.asList(new Named(strip(json.get("block").getAsString()), null), json.get("probability").getAsFloat()));
            case "blockstate_match":
                return new Processor("csh", Collections.singletonList(state(json.getAsJsonObject("block_state"))));
            case "random_blockstate_match":
                return new Processor("css", Arrays.asList(state(json.getAsJsonObject("block_state")), json.get("probability").getAsFloat()));
            case "tag_match":
                return new Processor("ctc", Collections.singletonList(new Named(strip(json.get("tag").getAsString()), null)));
            default:
                return new Processor("csa", Collections.emptyList());
        }
    }

    private static StateValue state(JsonObject json) {
        StateValue state = new StateValue(strip(json.get("Name").getAsString()));
        if (json.has("Properties")) {
            for (Map.Entry<String, JsonElement> property : json.getAsJsonObject("Properties").entrySet()) {
                state.properties.put(property.getKey(), property.getValue().getAsString());
            }
        }
        return state;
    }
}

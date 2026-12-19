package it.hurts.metallurgy_reforged.material;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Original1.4.1 numeric definitions shared by the three native implementations. */
public final class Materials {
    public record Definition(String name, float hardness, float blastResistance, int oreLevel,
                             int color, JsonObject armor, JsonObject tool, JsonObject original) {
        public boolean hasArmor() { return armor != null; }
        public int oreLight() { return oreLevel >= 5 && it.hurts.metallurgy_reforged.config.GeneralConfig.enableOreLight ? 5 : 0; }
        public boolean hasTools() { return tool != null; }
        public float tool(String key, float fallback) { return number(tool, key, fallback); }
        public float armor(String key, float fallback) { return number(armor, key, fallback); }
        public int defense(int index) { return armor.getAsJsonArray("damage_reduction").get(index).getAsInt(); }
    }

    /** Metals Minecraft itself provides on this version. Only their dust is registered. */
    public static final Set<String> VANILLA;
    /** Every metal Metallurgy provides items for. */
    public static final List<Definition> ALL;
    /** Every known metal, vanilla ones included. */
    public static final Map<String, Definition> BY_NAME;
    static {
        List<Definition> entries = new ArrayList<>();
        try (InputStream stream = Materials.class.getResourceAsStream("/assets/metallurgy/materials.json")) {
            if (stream == null) throw new IOException("Missing original material definitions");
            JsonArray array = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
            array=it.hurts.metallurgy_reforged.config.ConfigFiles.materialStats(array);
            for (JsonElement entry : array) {
                JsonObject value = entry.getAsJsonObject();
                entries.add(new Definition(value.get("name").getAsString(), value.get("hardness").getAsFloat(),
                    value.get("blast_resistance").getAsFloat(), value.get("ore_harvest_level").getAsInt(),
                    Integer.parseInt(value.get("color").getAsString(), 16), value.getAsJsonObject("armor_stats"),
                    value.getAsJsonObject("tool_stats"), value));
            }
        } catch (IOException | RuntimeException exception) {
            throw new ExceptionInInitializerError(exception);
        }
        VANILLA = vanilla();
        ALL = entries.stream().filter(entry -> !VANILLA.contains(entry.name())).toList();
        Map<String, Definition> map = new LinkedHashMap<>();
        for (Definition value : entries) {
            if (map.put(value.name(), value) != null) throw new IllegalStateException("Duplicate material " + value.name());
        }
        BY_NAME = Collections.unmodifiableMap(map);
    }
    private static Set<String> vanilla() {
        try (InputStream stream = Materials.class.getResourceAsStream("/assets/metallurgy/vanilla_metals.json")) {
            if (stream == null) return Set.of();
            Set<String> names = new HashSet<>();
            for (JsonElement name : JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray()) names.add(name.getAsString());
            return Set.copyOf(names);
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    /** Metals that also have a deepslate ore, metallurgy:deepslate_<metal>_ore. */
    public static final Set<String> DEEPSLATE_ORES = Set.of("adamantine", "atlarus", "carmot", "deep_iron", "infuscolium", "orichalcum", "osmium",
        "oureclase", "phosphorite", "platinum", "prometheum", "rubracium", "silver", "sulfur", "tin", "zinc");
    public static boolean hasDeepslateOre(String metal) { return DEEPSLATE_ORES.contains(metal); }
    /** The ore block ids of a metal: the stone ore, then the deepslate ore when it has one. */
    public static List<String> oreIds(String metal) {
        return hasDeepslateOre(metal) ? List.of("metallurgy:" + metal + "_ore", "metallurgy:deepslate_" + metal + "_ore") : List.of("metallurgy:" + metal + "_ore");
    }
    /** The metal name of a Metallurgy ore id ("metallurgy:tin_ore" or "metallurgy:deepslate_tin_ore"), else null. */
    public static String oreMetal(String id) {
        if (id == null || !id.startsWith("metallurgy:") || !id.endsWith("_ore")) return null;
        String metal = id.substring(11, id.length() - 4);
        if (metal.startsWith("deepslate_")) {metal = metal.substring(10); if (!hasDeepslateOre(metal)) return null;}
        return metal;
    }
    public static boolean isOre(String id, String metal) { return metal.equals(oreMetal(id)); }

    private static float number(JsonObject object, String key, float fallback) {
        return object != null && object.has(key) ? object.get(key).getAsFloat() : fallback;
    }

    private Materials() {}
}

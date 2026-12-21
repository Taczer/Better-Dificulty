package net.taczer.betterdifficulty.common.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class DifficultyConfigFiles {
    public static final String FILE_NAME = "difficulty.json";
    private static final int VERSION = 1;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private DifficultyConfigFiles() {}

    public static LoadResult load(Path filePath, DifficultyConfig target, Consumer<String> warningSink) {
        WarningCollector warnings = new WarningCollector(warningSink);
        target.resetToDefaults();

        boolean created = false;
        try {
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (!Files.exists(filePath)) {
                Files.writeString(filePath, toJson(target), StandardCharsets.UTF_8);
                created = true;
                return new LoadResult(filePath, true, warnings.count());
            }
        } catch (IOException exception) {
            warnings.warn("Config: failed to create config file " + filePath + ": " + exception.getMessage());
            return new LoadResult(filePath, false, warnings.count());
        }

        JsonObject root = parseRoot(filePath, warnings);
        if (root == null) {
            return new LoadResult(filePath, false, warnings.count());
        }

        applyGameStages(root, target.gameStages, warnings);
        applyDifficultyFeatures(root, target.difficultyFeatures, warnings);
        applyBloodMoon(root, target.bloodMoon, warnings);
        applyTreasureBags(root, target.treasureBags, warnings);
        return new LoadResult(filePath, false, warnings.count());
    }

    private static JsonObject parseRoot(Path filePath, WarningCollector warnings) {
        try {
            String content = Files.readString(filePath, StandardCharsets.UTF_8);
            JsonElement element = JsonParser.parseString(content);
            if (element.isJsonObject()) {
                return element.getAsJsonObject();
            }
            warnings.warn("Config: root must be a JSON object in " + filePath);
            return null;
        } catch (Exception exception) {
            warnings.warn("Config: failed to parse " + filePath + ": " + exception.getMessage());
            return null;
        }
    }

    private static void applyGameStages(JsonObject root, DifficultyConfig.GameStages target, WarningCollector warnings) {
        JsonObject section = getObject(root, "game_stages", warnings);
        if (section == null) {
            return;
        }
        target.crdPenaltyExpert = getFloat(section, "crd_penalty_expert", target.crdPenaltyExpert, warnings);
        target.crdPenaltyMaster = getFloat(section, "crd_penalty_master", target.crdPenaltyMaster, warnings);
    }

    private static void applyDifficultyFeatures(
        JsonObject root,
        DifficultyConfig.DifficultyFeatures target,
        WarningCollector warnings
    ) {
        JsonObject section = getObject(root, "difficulty_features", warnings);
        if (section == null) {
            return;
        }
        target.spawnRateIncreaserEnabled = getBoolean(section, "spawn_rate_increaser_enabled", target.spawnRateIncreaserEnabled, warnings);
        target.spawnRateExpertMultiplier = getFloat(section, "spawn_rate_expert_multiplier", target.spawnRateExpertMultiplier, warnings);
        target.spawnRateMasterMultiplier = getFloat(section, "spawn_rate_master_multiplier", target.spawnRateMasterMultiplier, warnings);

        JsonObject toggles = getObject(section, "feature_toggles", warnings);
        if (toggles == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> entry : toggles.entrySet()) {
            JsonElement value = entry.getValue();
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
                warnings.warn("Config: difficulty_features.feature_toggles." + entry.getKey() + " must be boolean");
                continue;
            }
            target.featureToggles.put(entry.getKey(), value.getAsBoolean());
        }
    }

    private static void applyBloodMoon(JsonObject root, DifficultyConfig.BloodMoon target, WarningCollector warnings) {
        JsonObject section = getObject(root, "blood_moon", warnings);
        if (section == null) {
            return;
        }

        target.enabled = getBoolean(section, "enabled", target.enabled, warnings);
        target.startTime = clamp(getLong(section, "start_time", target.startTime, warnings), 0L, 23999L);
        target.endTime = clamp(getLong(section, "end_time", target.endTime, warnings), 0L, 23999L);
        target.nightTriggerChance = clamp(getFloat(section, "night_trigger_chance", target.nightTriggerChance, warnings), 0.0f, 1.0f);
        target.scheduleMode = parseScheduleMode(getString(section, "schedule_mode", target.scheduleMode, warnings), warnings);
        target.nthNight = Math.max(1, getInt(section, "nth_night", target.nthNight, warnings));
        target.spawnRateMultiplier = Math.max(1.0f, getFloat(section, "spawn_rate_multiplier", target.spawnRateMultiplier, warnings));
        target.surfaceSpawnOnly = getBoolean(section, "surface_spawn_only", target.surfaceSpawnOnly, warnings);
        target.spawnWhitelist.clear();
        target.spawnWhitelist.addAll(readStringArray(section, "spawn_whitelist", warnings));
        target.spawnBlacklist.clear();
        target.spawnBlacklist.addAll(readStringArray(section, "spawn_blacklist", warnings));
        target.mobsDropLoot = getBoolean(section, "mobs_drop_loot", target.mobsDropLoot, warnings);
        target.preventSleep = getBoolean(section, "prevent_sleep", target.preventSleep, warnings);
        target.clientVisualIntensity = clamp(getFloat(section, "client_visual_intensity", target.clientVisualIntensity, warnings), 0.0f, 1.0f);
        target.crdPenalty = getFloat(section, "crd_penalty", target.crdPenalty, warnings);

        JsonArray specialSpawns = getArray(section, "special_spawns", warnings);
        if (specialSpawns == null) {
            return;
        }
        target.specialSpawns.clear();
        for (JsonElement element : specialSpawns) {
            if (!element.isJsonObject()) {
                warnings.warn("Config: blood_moon.special_spawns entries must be objects");
                continue;
            }
            JsonObject ruleObject = element.getAsJsonObject();
            String entityType = getString(ruleObject, "entity_type", "", warnings);
            if (entityType.isBlank()) {
                warnings.warn("Config: blood_moon.special_spawns entry missing non-empty entity_type");
                continue;
            }
            DifficultyConfig.SpecialSpawn rule = new DifficultyConfig.SpecialSpawn();
            rule.entityType = entityType;
            rule.chance = clamp(getFloat(ruleObject, "chance", rule.chance, warnings), 0.0f, 1.0f);
            rule.nbtTag = DifficultyConfig.upgradeLegacyNbtTag(getString(ruleObject, "nbt_tag", rule.nbtTag, warnings));
            target.specialSpawns.add(rule);
        }
    }

    private static void applyTreasureBags(JsonObject root, DifficultyConfig.TreasureBags target, WarningCollector warnings) {
        JsonObject section = getObject(root, "treasure_bags", warnings);
        if (section == null) {
            return;
        }
        target.fishingRequirement = Math.max(1, getInt(section, "fishing_requirement", target.fishingRequirement, warnings));
        target.showProgressTooltip = getBoolean(section, "show_progress_tooltip", target.showProgressTooltip, warnings);
    }

    private static JsonObject getObject(JsonObject parent, String key, WarningCollector warnings) {
        if (!parent.has(key)) {
            return null;
        }
        JsonElement value = parent.get(key);
        if (value.isJsonObject()) {
            return value.getAsJsonObject();
        }
        warnings.warn("Config: field '" + key + "' must be an object");
        return null;
    }

    private static JsonArray getArray(JsonObject parent, String key, WarningCollector warnings) {
        if (!parent.has(key)) {
            return null;
        }
        JsonElement value = parent.get(key);
        if (value.isJsonArray()) {
            return value.getAsJsonArray();
        }
        warnings.warn("Config: field '" + key + "' must be an array");
        return null;
    }

    private static boolean getBoolean(JsonObject parent, String key, boolean fallback, WarningCollector warnings) {
        if (!parent.has(key)) {
            return fallback;
        }
        JsonElement value = parent.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean()) {
            return value.getAsBoolean();
        }
        warnings.warn("Config: field '" + key + "' must be boolean");
        return fallback;
    }

    private static String getString(JsonObject parent, String key, String fallback, WarningCollector warnings) {
        if (!parent.has(key)) {
            return fallback;
        }
        JsonElement value = parent.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            return value.getAsString();
        }
        warnings.warn("Config: field '" + key + "' must be string");
        return fallback;
    }

    private static int getInt(JsonObject parent, String key, int fallback, WarningCollector warnings) {
        if (!parent.has(key)) {
            return fallback;
        }
        JsonElement value = parent.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            return value.getAsInt();
        }
        warnings.warn("Config: field '" + key + "' must be number");
        return fallback;
    }

    private static long getLong(JsonObject parent, String key, long fallback, WarningCollector warnings) {
        if (!parent.has(key)) {
            return fallback;
        }
        JsonElement value = parent.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            return value.getAsLong();
        }
        warnings.warn("Config: field '" + key + "' must be number");
        return fallback;
    }

    private static float getFloat(JsonObject parent, String key, float fallback, WarningCollector warnings) {
        if (!parent.has(key)) {
            return fallback;
        }
        JsonElement value = parent.get(key);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            return value.getAsFloat();
        }
        warnings.warn("Config: field '" + key + "' must be number");
        return fallback;
    }

    private static String parseScheduleMode(String value, WarningCollector warnings) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || normalized.equals("chance") || normalized.equals("nth_night") || normalized.equals("full_moon")) {
            return normalized.isEmpty() ? "chance" : normalized;
        }
        warnings.warn("Config: field 'schedule_mode' must be one of chance|nth_night|full_moon");
        return "chance";
    }

    private static List<String> readStringArray(JsonObject parent, String key, WarningCollector warnings) {
        JsonArray array = getArray(parent, key, warnings);
        if (array == null) {
            return List.of();
        }
        List<String> values = new java.util.ArrayList<>();
        for (JsonElement element : array) {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                String value = element.getAsString().trim();
                if (!value.isEmpty()) {
                    values.add(value);
                }
            } else {
                warnings.warn("Config: field '" + key + "' entries must be strings");
            }
        }
        return values;
    }

    private static long clamp(long value, long min, long max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String toJson(DifficultyConfig config) {
        JsonObject root = new JsonObject();
        root.addProperty("version", VERSION);

        JsonObject gameStages = new JsonObject();
        gameStages.addProperty("crd_penalty_expert", config.gameStages.crdPenaltyExpert);
        gameStages.addProperty("crd_penalty_master", config.gameStages.crdPenaltyMaster);
        root.add("game_stages", gameStages);

        JsonObject difficultyFeatures = new JsonObject();
        difficultyFeatures.addProperty("spawn_rate_increaser_enabled", config.difficultyFeatures.spawnRateIncreaserEnabled);
        difficultyFeatures.addProperty("spawn_rate_expert_multiplier", config.difficultyFeatures.spawnRateExpertMultiplier);
        difficultyFeatures.addProperty("spawn_rate_master_multiplier", config.difficultyFeatures.spawnRateMasterMultiplier);
        JsonObject toggles = new JsonObject();
        for (Map.Entry<String, Boolean> entry : config.difficultyFeatures.featureToggles.entrySet()) {
            toggles.addProperty(entry.getKey(), entry.getValue());
        }
        difficultyFeatures.add("feature_toggles", toggles);
        root.add("difficulty_features", difficultyFeatures);

        JsonObject bloodMoon = new JsonObject();
        bloodMoon.addProperty("enabled", config.bloodMoon.enabled);
        bloodMoon.addProperty("start_time", config.bloodMoon.startTime);
        bloodMoon.addProperty("end_time", config.bloodMoon.endTime);
        bloodMoon.addProperty("night_trigger_chance", config.bloodMoon.nightTriggerChance);
        bloodMoon.addProperty("_schedule_mode_comment", "chance | nth_night | full_moon");
        bloodMoon.addProperty("schedule_mode", config.bloodMoon.scheduleMode);
        bloodMoon.addProperty("nth_night", config.bloodMoon.nthNight);
        bloodMoon.addProperty("spawn_rate_multiplier", config.bloodMoon.spawnRateMultiplier);
        bloodMoon.addProperty("surface_spawn_only", config.bloodMoon.surfaceSpawnOnly);
        JsonArray spawnWhitelist = new JsonArray();
        for (String entry : config.bloodMoon.spawnWhitelist) {
            spawnWhitelist.add(entry);
        }
        bloodMoon.add("spawn_whitelist", spawnWhitelist);
        JsonArray spawnBlacklist = new JsonArray();
        for (String entry : config.bloodMoon.spawnBlacklist) {
            spawnBlacklist.add(entry);
        }
        bloodMoon.add("spawn_blacklist", spawnBlacklist);
        bloodMoon.addProperty("mobs_drop_loot", config.bloodMoon.mobsDropLoot);
        bloodMoon.addProperty("prevent_sleep", config.bloodMoon.preventSleep);
        bloodMoon.addProperty("client_visual_intensity", config.bloodMoon.clientVisualIntensity);
        bloodMoon.addProperty("crd_penalty", config.bloodMoon.crdPenalty);
        JsonArray specialSpawns = new JsonArray();
        for (DifficultyConfig.SpecialSpawn rule : config.bloodMoon.specialSpawns) {
            JsonObject obj = new JsonObject();
            obj.addProperty("entity_type", rule.entityType);
            obj.addProperty("chance", rule.chance);
            obj.addProperty("nbt_tag", rule.nbtTag);
            specialSpawns.add(obj);
        }
        bloodMoon.add("special_spawns", specialSpawns);
        root.add("blood_moon", bloodMoon);

        JsonObject treasureBags = new JsonObject();
        treasureBags.addProperty("fishing_requirement", config.treasureBags.fishingRequirement);
        treasureBags.addProperty("show_progress_tooltip", config.treasureBags.showProgressTooltip);
        root.add("treasure_bags", treasureBags);

        return GSON.toJson(root) + System.lineSeparator();
    }

    public record LoadResult(Path filePath, boolean created, int warningCount) {}

    private static final class WarningCollector {
        private final Consumer<String> sink;
        private int warningCount;

        private WarningCollector(Consumer<String> sink) {
            this.sink = sink == null ? message -> {} : sink;
        }

        void warn(String message) {
            warningCount++;
            sink.accept(message);
        }

        int count() {
            return warningCount;
        }
    }
}

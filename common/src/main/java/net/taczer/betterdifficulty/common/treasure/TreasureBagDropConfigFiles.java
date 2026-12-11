package net.taczer.betterdifficulty.common.treasure;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.taczer.betterdifficulty.common.api.TreasureBagType;

public final class TreasureBagDropConfigFiles {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int FILE_VERSION = 1;

    public static LoadResult loadAll(Path rootDirectory, Consumer<String> warningSink) {
        int createdFiles = 0;
        int loadedFiles = 0;
        int warningCount = 0;
        Map<TreasureBagType, BagFile> loaded = new EnumMap<>(TreasureBagType.class);

        try {
            Files.createDirectories(rootDirectory);
        } catch (IOException exception) {
            warningSink.accept("Failed to create treasure bag config directory: " + rootDirectory + " (" + exception.getMessage() + ")");
            return new LoadResult(rootDirectory, loaded, loadedFiles, createdFiles, 1);
        }

        for (TreasureBagType bagType : TreasureBagType.values()) {
            Path file = rootDirectory.resolve(bagType.idPath() + ".json");
            if (Files.notExists(file)) {
                try {
                    writeDefaultFile(file, bagType);
                    createdFiles++;
                } catch (IOException exception) {
                    warningSink.accept("Failed to write default treasure bag config: " + file + " (" + exception.getMessage() + ")");
                    warningCount++;
                    continue;
                }
            }

            ParseResult parsed = readBagFile(file, bagType, warningSink);
            warningCount += parsed.warningCount();
            if (parsed.bagFile() != null) {
                loaded.put(bagType, parsed.bagFile());
                loadedFiles++;
            }
        }

        return new LoadResult(rootDirectory, loaded, loadedFiles, createdFiles, warningCount);
    }

    private static ParseResult readBagFile(Path file, TreasureBagType bagType, Consumer<String> warningSink) {
        int warnings = 0;
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (!element.isJsonObject()) {
                warningSink.accept("Treasure bag config is not an object: " + file);
                return new ParseResult(null, 1);
            }
            JsonObject json = element.getAsJsonObject();
            int version = getInt(json, "version", FILE_VERSION);
            int rolls = getInt(json, "rolls", 0);
            if (rolls < 0) {
                warningSink.accept("Invalid rolls in " + file + ": " + rolls + " (must be >= 0)");
                warnings++;
                rolls = 0;
            }

            JsonElement rawEntries = json.get("entries");
            if (rawEntries == null || !rawEntries.isJsonArray()) {
                warningSink.accept("Missing or invalid entries array in " + file);
                return new ParseResult(null, warnings + 1);
            }

            List<Entry> entries = new ArrayList<>();
            JsonArray array = rawEntries.getAsJsonArray();
            for (int index = 0; index < array.size(); index++) {
                JsonElement rawEntry = array.get(index);
                if (!rawEntry.isJsonObject()) {
                    warningSink.accept("Entry #" + index + " in " + file + " is not an object.");
                    warnings++;
                    continue;
                }
                JsonObject entryJson = rawEntry.getAsJsonObject();
                String item = getString(entryJson, "item", "");
                int weight = getInt(entryJson, "weight", 0);
                double chance = getDouble(entryJson, "chance", -1.0d);
                int minCount = getInt(entryJson, "min_count", 0);
                int maxCount = getInt(entryJson, "max_count", 0);

                boolean valid = true;
                if (item.isBlank()) {
                    warningSink.accept("Entry #" + index + " in " + file + " has empty item.");
                    valid = false;
                }
                if (weight <= 0) {
                    warningSink.accept("Entry #" + index + " in " + file + " has invalid weight: " + weight);
                    valid = false;
                }
                if (chance < 0.0d || chance > 100.0d) {
                    warningSink.accept("Entry #" + index + " in " + file + " has invalid chance: " + chance + " (expected 0..100)");
                    valid = false;
                }
                if (minCount < 1) {
                    warningSink.accept("Entry #" + index + " in " + file + " has invalid min_count: " + minCount + " (expected >= 1)");
                    valid = false;
                }
                if (maxCount < minCount) {
                    warningSink.accept("Entry #" + index + " in " + file + " has invalid max_count: " + maxCount + " (expected >= min_count)");
                    valid = false;
                }

                if (!valid) {
                    warnings++;
                    continue;
                }

                entries.add(new Entry(item, weight, chance, minCount, maxCount));
            }

            if (entries.isEmpty()) {
                warningSink.accept("No valid entries in " + file + " for bag " + bagType.idPath() + ". Falling back to built-in loot.");
                return new ParseResult(null, warnings + 1);
            }

            return new ParseResult(new BagFile(version, rolls, List.copyOf(entries)), warnings);
        } catch (IOException | JsonParseException exception) {
            warningSink.accept("Failed to parse treasure bag config file " + file + ": " + exception.getMessage());
            return new ParseResult(null, 1);
        }
    }

    private static void writeDefaultFile(Path file, TreasureBagType bagType) throws IOException {
        Files.createDirectories(file.getParent());
        JsonObject root = new JsonObject();
        root.addProperty("version", FILE_VERSION);
        root.addProperty("rolls", 2);

        JsonArray entries = new JsonArray();
        for (Entry entry : defaultEntries(bagType)) {
            JsonObject object = new JsonObject();
            object.addProperty("item", entry.item());
            object.addProperty("weight", entry.weight());
            object.addProperty("chance", entry.chance());
            object.addProperty("min_count", entry.minCount());
            object.addProperty("max_count", entry.maxCount());
            entries.add(object);
        }
        root.add("entries", entries);

        try (Writer writer = Files.newBufferedWriter(file)) {
            GSON.toJson(root, writer);
        }
    }

    private static List<Entry> defaultEntries(TreasureBagType bagType) {
        return switch (bagType) {
            case ANGLER -> List.of(
                new Entry("minecraft:cod", 6, 100.0d, 2, 6),
                new Entry("minecraft:salmon", 4, 100.0d, 1, 4),
                new Entry("minecraft:prismarine_shard", 3, 65.0d, 1, 3)
            );
            case ELDER_GUARDIAN -> List.of(
                new Entry("minecraft:prismarine_crystals", 6, 100.0d, 2, 5),
                new Entry("minecraft:sponge", 2, 50.0d, 1, 2),
                new Entry("minecraft:nautilus_shell", 3, 70.0d, 1, 2)
            );
            case ENDER_DRAGON -> List.of(
                new Entry("minecraft:dragon_breath", 5, 100.0d, 1, 3),
                new Entry("minecraft:ender_pearl", 5, 100.0d, 3, 8),
                new Entry("minecraft:obsidian", 2, 55.0d, 4, 12)
            );
            case PILLAGER -> List.of(
                new Entry("minecraft:emerald", 6, 100.0d, 2, 7),
                new Entry("minecraft:crossbow", 2, 40.0d, 1, 1),
                new Entry("minecraft:arrow", 4, 90.0d, 4, 16)
            );
            case WARDEN -> List.of(
                new Entry("minecraft:echo_shard", 6, 100.0d, 1, 3),
                new Entry("minecraft:sculk_catalyst", 2, 55.0d, 1, 1),
                new Entry("minecraft:diamond", 2, 30.0d, 1, 3)
            );
            case WITHER -> List.of(
                new Entry("minecraft:nether_star", 1, 75.0d, 1, 1),
                new Entry("minecraft:blaze_rod", 5, 100.0d, 2, 6),
                new Entry("minecraft:coal", 4, 90.0d, 4, 16)
            );
            case ELDER -> List.of(
                new Entry("minecraft:netherite_scrap", 1, 35.0d, 1, 2),
                new Entry("minecraft:enchanted_golden_apple", 1, 15.0d, 1, 1),
                new Entry("minecraft:diamond", 4, 100.0d, 2, 6),
                new Entry("minecraft:experience_bottle", 5, 85.0d, 2, 8)
            );
        };
    }

    private static int getInt(JsonObject object, String key, int fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        return element.getAsInt();
    }

    private static double getDouble(JsonObject object, String key, double fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        return element.getAsDouble();
    }

    private static String getString(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return fallback;
        }
        return element.getAsString();
    }

    public record Entry(String item, int weight, double chance, int minCount, int maxCount) {}

    public record BagFile(int version, int rolls, List<Entry> entries) {}

    public record LoadResult(Path rootDirectory, Map<TreasureBagType, BagFile> bagFiles, int loadedFiles, int createdFiles, int warningCount) {}

    private record ParseResult(BagFile bagFile, int warningCount) {}

    private TreasureBagDropConfigFiles() {}
}

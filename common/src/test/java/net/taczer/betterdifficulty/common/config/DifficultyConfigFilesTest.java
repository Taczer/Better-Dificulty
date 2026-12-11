package net.taczer.betterdifficulty.common.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DifficultyConfigFilesTest {
    @TempDir
    Path tempDir;

    @Test
    void createsConfigFileWithDefaultsWhenMissing() {
        DifficultyConfig config = new DifficultyConfig();
        List<String> warnings = new ArrayList<>();
        Path file = tempDir.resolve(DifficultyConfigFiles.FILE_NAME);

        DifficultyConfigFiles.LoadResult result = DifficultyConfigFiles.load(file, config, warnings::add);

        assertTrue(result.created());
        assertTrue(Files.exists(file));
        assertEquals(0, result.warningCount());
        assertTrue(config.bloodMoon.enabled);
        assertEquals("chance", config.bloodMoon.scheduleMode);
        assertEquals(7, config.bloodMoon.nthNight);
        assertFalse(config.bloodMoon.surfaceSpawnOnly);
        assertEquals(16, config.treasureBags.fishingRequirement);
        assertTrue(warnings.isEmpty());
    }

    @Test
    void loadsOverriddenFieldsFromConfigFile() throws Exception {
        DifficultyConfig config = new DifficultyConfig();
        List<String> warnings = new ArrayList<>();
        Path file = tempDir.resolve(DifficultyConfigFiles.FILE_NAME);

        String json = """
            {
              "blood_moon": {
                "enabled": false,
                "night_trigger_chance": 0.25,
                "schedule_mode": "nth_night",
                "nth_night": 9,
                "spawn_whitelist": ["minecraft:zombie"],
                "spawn_blacklist": ["minecraft:skeleton"],
                "mobs_drop_loot": true
              },
              "treasure_bags": {
                "fishing_requirement": 42
              },
              "difficulty_features": {
                "feature_toggles": {
                  "spawn_killer_bunny": false
                }
              }
            }
            """;
        Files.writeString(file, json, StandardCharsets.UTF_8);

        DifficultyConfigFiles.LoadResult result = DifficultyConfigFiles.load(file, config, warnings::add);

        assertFalse(result.created());
        assertEquals(0, result.warningCount());
        assertFalse(config.bloodMoon.enabled);
        assertEquals(0.25f, config.bloodMoon.nightTriggerChance);
        assertEquals("nth_night", config.bloodMoon.scheduleMode);
        assertEquals(9, config.bloodMoon.nthNight);
        assertEquals(List.of("minecraft:zombie"), config.bloodMoon.spawnWhitelist);
        assertEquals(List.of("minecraft:skeleton"), config.bloodMoon.spawnBlacklist);
        assertTrue(config.bloodMoon.mobsDropLoot);
        assertEquals(42, config.treasureBags.fishingRequirement);
        assertFalse(config.difficultyFeatures.featureToggles.get("spawn_killer_bunny"));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void invalidScheduleModeFallsBackToChanceAndClampsNthNight() throws Exception {
        DifficultyConfig config = new DifficultyConfig();
        List<String> warnings = new ArrayList<>();
        Path file = tempDir.resolve(DifficultyConfigFiles.FILE_NAME);

        String json = """
            {
              "blood_moon": {
                "schedule_mode": "invalid_mode",
                "nth_night": 0
              }
            }
            """;
        Files.writeString(file, json, StandardCharsets.UTF_8);

        DifficultyConfigFiles.LoadResult result = DifficultyConfigFiles.load(file, config, warnings::add);

        assertFalse(result.created());
        assertEquals("chance", config.bloodMoon.scheduleMode);
        assertEquals(1, config.bloodMoon.nthNight);
        assertEquals(1, result.warningCount());
        assertFalse(warnings.isEmpty());
    }
}

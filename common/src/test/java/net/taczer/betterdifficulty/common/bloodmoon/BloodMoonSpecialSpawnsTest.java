package net.taczer.betterdifficulty.common.bloodmoon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.taczer.betterdifficulty.common.config.DifficultyConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class BloodMoonSpecialSpawnsTest {
    @AfterEach
    void tearDown() {
        BloodMoonSpecialSpawns.clearParseCache();
    }

    @Test
    void parseTagAcceptsValidCompoundSnbt() {
        BloodMoonSpecialSpawns.ParsedTag parsed = BloodMoonSpecialSpawns.parseTagForTests("{Health:20.0f,CanPickUpLoot:1b}");

        assertTrue(parsed.valid());
        assertNotNull(parsed.compoundTag());
        assertEquals(20.0f, parsed.compoundTag().getFloatOr("Health", 0.0f));
        assertTrue(parsed.compoundTag().getBooleanOr("CanPickUpLoot", false));
    }

    @Test
    void defaultNbtTagsUseCurrentEntityFormat() {
        for (DifficultyConfig.SpecialSpawn rule : new DifficultyConfig.BloodMoon().specialSpawns) {
            BloodMoonSpecialSpawns.ParsedTag parsed = BloodMoonSpecialSpawns.parseTagForTests(rule.nbtTag);

            assertTrue(parsed.valid(), parsed.errorMessage());
            assertTrue(parsed.compoundTag().contains("equipment"), rule.entityType);
            assertTrue(parsed.compoundTag().contains("drop_chances"), rule.entityType);
        }
    }

    @Test
    void legacyDefaultNbtTagFromOldConfigIsUpgraded() {
        String legacySkeleton = "{HandItems:[{id:\"minecraft:bow\",count:1,components:{\"minecraft:enchantments\":{levels:{\"minecraft:power\":5}}}}],HandDropChances:[0.35f]}";
        String skeletonDefault = new DifficultyConfig.BloodMoon().specialSpawns.get(1).nbtTag;

        assertEquals(skeletonDefault, DifficultyConfig.upgradeLegacyNbtTag(legacySkeleton));
        assertEquals("{Health:5.0f}", DifficultyConfig.upgradeLegacyNbtTag("{Health:5.0f}"));
    }

    @Test
    void parseTagRejectsInvalidSnbt() {
        BloodMoonSpecialSpawns.ParsedTag parsed = BloodMoonSpecialSpawns.parseTagForTests("{ this is not valid }");

        assertFalse(parsed.valid());
        assertNotNull(parsed.errorMessage());
        assertFalse(parsed.errorMessage().isBlank());
    }

    @Test
    void resolveTagUsesCacheForRepeatedInput() {
        BloodMoonSpecialSpawns.ParsedTag first = BloodMoonSpecialSpawns.resolveTagForTests("{CustomName:\"\\\"Test\\\"\"}");
        BloodMoonSpecialSpawns.ParsedTag second = BloodMoonSpecialSpawns.resolveTagForTests("{CustomName:\"\\\"Test\\\"\"}");

        assertSame(first, second);
        assertEquals(1, BloodMoonSpecialSpawns.cacheSizeForTests());
    }
}

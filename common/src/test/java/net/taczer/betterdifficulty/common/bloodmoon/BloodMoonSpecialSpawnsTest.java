package net.taczer.betterdifficulty.common.bloodmoon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertEquals(20.0f, parsed.compoundTag().getFloat("Health"));
        assertTrue(parsed.compoundTag().getBoolean("CanPickUpLoot"));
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

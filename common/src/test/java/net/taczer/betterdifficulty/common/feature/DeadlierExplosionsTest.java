package net.taczer.betterdifficulty.common.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DeadlierExplosionsTest {
    @Test
    void radiusGrowsUpToMajruszMultiplierWithRegionalDifficulty() {
        assertEquals(4.0f, DeadlierExplosions.scaledRadius(4.0f, 0.0f), 1e-5f);
        assertEquals(4.0f * 1.2599f, DeadlierExplosions.scaledRadius(4.0f, 1.0f), 1e-4f);
        assertEquals(4.0f + 4.0f * 0.5f * 0.2599f, DeadlierExplosions.scaledRadius(4.0f, 0.5f), 1e-4f);
    }
}

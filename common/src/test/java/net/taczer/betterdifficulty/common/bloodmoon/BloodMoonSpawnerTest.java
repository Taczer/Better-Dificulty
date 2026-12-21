package net.taczer.betterdifficulty.common.bloodmoon;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class BloodMoonSpawnerTest {
    @Test
    void whitelistAllowsOnlyConfiguredEntities() {
        Identifier zombie = Identifier.fromNamespaceAndPath("minecraft", "zombie");
        Identifier skeleton = Identifier.fromNamespaceAndPath("minecraft", "skeleton");

        assertTrue(BloodMoonSpawner.isAllowedEntityType(zombie, List.of("minecraft:zombie"), List.of()));
        assertFalse(BloodMoonSpawner.isAllowedEntityType(skeleton, List.of("minecraft:zombie"), List.of()));
    }

    @Test
    void blacklistBlocksConfiguredEntitiesWhenWhitelistIsEmpty() {
        Identifier zombie = Identifier.fromNamespaceAndPath("minecraft", "zombie");
        Identifier skeleton = Identifier.fromNamespaceAndPath("minecraft", "skeleton");

        assertFalse(BloodMoonSpawner.isAllowedEntityType(zombie, List.of(), List.of("minecraft:zombie")));
        assertTrue(BloodMoonSpawner.isAllowedEntityType(skeleton, List.of(), List.of("minecraft:zombie")));
    }

    @Test
    void whitelistTakesPriorityOverBlacklist() {
        Identifier zombie = Identifier.fromNamespaceAndPath("minecraft", "zombie");
        Identifier skeleton = Identifier.fromNamespaceAndPath("minecraft", "skeleton");

        assertTrue(BloodMoonSpawner.isAllowedEntityType(zombie, List.of("minecraft:zombie"), List.of("minecraft:zombie")));
        assertFalse(BloodMoonSpawner.isAllowedEntityType(skeleton, List.of("minecraft:zombie"), List.of()));
    }

    @Test
    void emptyWhitelistMeansNoWhitelistFilter() {
        Identifier zombie = Identifier.fromNamespaceAndPath("minecraft", "zombie");
        Identifier skeleton = Identifier.fromNamespaceAndPath("minecraft", "skeleton");

        assertTrue(BloodMoonSpawner.isAllowedEntityType(zombie, List.of(), List.of()));
        assertTrue(BloodMoonSpawner.isAllowedEntityType(skeleton, List.of(), List.of()));
    }

    @Test
    void surfaceSpawnOnlyRequiresVisibleSky() {
        assertTrue(BloodMoonSpawner.isEligiblePosition(32 * 32, true, true));
        assertFalse(BloodMoonSpawner.isEligiblePosition(32 * 32, true, false));
        assertTrue(BloodMoonSpawner.isEligiblePosition(32 * 32, false, false));
    }
}

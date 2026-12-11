package net.taczer.betterdifficulty.common.treasure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class TreasureBagRollerTest {
    @Test
    void chanceZeroAlwaysProducesNoLoot() {
        Map<String, Integer> rolled = TreasureBagRoller.roll(
            3,
            List.of(new TreasureBagRoller.RollEntry<>("diamond", 1, 0.0d, 1, 1)),
            RandomSource.create(19L)
        );

        assertTrue(rolled.isEmpty());
    }

    @Test
    void sumsDuplicatesAcrossRolls() {
        Map<String, Integer> rolled = TreasureBagRoller.roll(
            2,
            List.of(new TreasureBagRoller.RollEntry<>("emerald", 1, 100.0d, 2, 2)),
            RandomSource.create(33L)
        );

        assertEquals(1, rolled.size());
        assertEquals(4, rolled.get("emerald"));
    }

    @Test
    void weightedRollCanSelectBothEntries() {
        Map<String, Integer> rolled = TreasureBagRoller.roll(
            128,
            List.of(
                new TreasureBagRoller.RollEntry<>("a", 1, 100.0d, 1, 1),
                new TreasureBagRoller.RollEntry<>("b", 1, 100.0d, 1, 1)
            ),
            RandomSource.create(7L)
        );

        assertTrue(rolled.containsKey("a"));
        assertTrue(rolled.containsKey("b"));
        assertEquals(128, rolled.get("a") + rolled.get("b"));
    }
}

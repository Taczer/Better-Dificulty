package net.taczer.betterdifficulty.common.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.taczer.betterdifficulty.common.api.GameStage;
import org.junit.jupiter.api.Test;

class DifficultyConfigTest {
    @Test
    void companionChanceFollowsSpawnRateMultipliersAndKeepsNormalVanilla() {
        DifficultyConfig config = new DifficultyConfig();
        assertEquals(0.0f, config.difficultyFeatures.companionChance(GameStage.NORMAL), 1e-6f);
        assertEquals(0.10f, config.difficultyFeatures.companionChance(GameStage.EXPERT), 1e-6f);
        assertEquals(0.20f, config.difficultyFeatures.companionChance(GameStage.MASTER), 1e-6f);

        config.difficultyFeatures.spawnRateMasterMultiplier = 1.5f;
        assertEquals(0.5f, config.difficultyFeatures.companionChance(GameStage.MASTER), 1e-6f);

        config.difficultyFeatures.spawnRateIncreaserEnabled = false;
        assertEquals(0.0f, config.difficultyFeatures.companionChance(GameStage.MASTER), 1e-6f);
    }

    @Test
    void crdPenaltyAddsStageAndBloodMoon() {
        DifficultyConfig config = new DifficultyConfig();
        assertEquals(0.0f, config.crdPenalty(GameStage.NORMAL, false), 1e-6f);
        assertEquals(0.15f, config.crdPenalty(GameStage.EXPERT, false), 1e-6f);
        assertEquals(0.30f, config.crdPenalty(GameStage.MASTER, false), 1e-6f);
        assertEquals(0.80f, config.crdPenalty(GameStage.MASTER, true), 1e-6f);
    }

    @Test
    void bloodMoonCapScalesWithMultiplier() {
        DifficultyConfig config = new DifficultyConfig();
        assertEquals(70, config.bloodMoon.extraMonsterCap(70));
        config.bloodMoon.spawnRateMultiplier = 1.0f;
        assertEquals(0, config.bloodMoon.extraMonsterCap(70));
        config.bloodMoon.spawnRateMultiplier = 1.5f;
        assertEquals(35, config.bloodMoon.extraMonsterCap(70));
        config.bloodMoon.spawnRateMultiplier = 0.5f;
        assertEquals(0, config.bloodMoon.extraMonsterCap(70));
    }
}

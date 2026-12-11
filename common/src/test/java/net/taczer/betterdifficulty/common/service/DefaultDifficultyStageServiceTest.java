package net.taczer.betterdifficulty.common.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.api.PlatformHooks;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import net.taczer.betterdifficulty.common.state.WorldStateStore;
import org.junit.jupiter.api.Test;

class DefaultDifficultyStageServiceTest {
    @Test
    void increasesStageOnlyForward() {
        AtomicInteger dirtyCalls = new AtomicInteger();
        PlatformHooks hooks = new PlatformHooks() {
            @Override
            public void markWorldStateDirty() {
                dirtyCalls.incrementAndGet();
            }

            @Override
            public void sendTreasureProgressSync(UUID playerId, TreasureBagType bagType, PlayerTreasureProgress.BagProgress bagProgress, int[] newlyUnlockedIndices) {}
        };

        DefaultDifficultyStageService service = new DefaultDifficultyStageService(new WorldStateStore(), hooks);
        assertEquals(GameStage.NORMAL, service.getGlobalStage());
        assertTrue(service.increaseGlobalStage(GameStage.EXPERT));
        assertEquals(GameStage.EXPERT, service.getGlobalStage());
        assertFalse(service.increaseGlobalStage(GameStage.EXPERT));
        assertTrue(service.increaseGlobalStage(GameStage.MASTER));
        assertEquals(GameStage.MASTER, service.getGlobalStage());
        assertEquals(2, dirtyCalls.get());
    }

    @Test
    void storesPlayerStageIndependently() {
        PlatformHooks hooks = new PlatformHooks() {
            @Override
            public void markWorldStateDirty() {}

            @Override
            public void sendTreasureProgressSync(UUID playerId, TreasureBagType bagType, PlayerTreasureProgress.BagProgress bagProgress, int[] newlyUnlockedIndices) {}
        };
        DefaultDifficultyStageService service = new DefaultDifficultyStageService(new WorldStateStore(), hooks);
        UUID playerId = UUID.randomUUID();

        service.setGlobalStage(GameStage.EXPERT);
        assertEquals(GameStage.EXPERT, service.getPlayerStage(playerId));
        service.setPlayerStage(playerId, GameStage.MASTER);
        assertEquals(GameStage.MASTER, service.getPlayerStage(playerId));
    }
}

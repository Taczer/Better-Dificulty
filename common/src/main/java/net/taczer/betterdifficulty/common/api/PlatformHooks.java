package net.taczer.betterdifficulty.common.api;

import java.util.UUID;

public interface PlatformHooks {
    void markWorldStateDirty();

    void sendTreasureProgressSync(UUID playerId, TreasureBagType bagType, PlayerTreasureProgress.BagProgress bagProgress, int[] newlyUnlockedIndices);
}

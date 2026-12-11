package net.taczer.betterdifficulty.common.api;

import java.util.UUID;

public interface NetworkPackets {
    void syncTreasureProgress(UUID playerId, TreasureBagType bagType, PlayerTreasureProgress.BagProgress progress, int[] unlockedIndices);
}

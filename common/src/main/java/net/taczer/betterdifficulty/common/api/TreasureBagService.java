package net.taczer.betterdifficulty.common.api;

import java.util.List;
import java.util.UUID;

public interface TreasureBagService {
    void awardBag(UUID playerId, TreasureBagType bagType, int count);

    BagOpenResult openBag(UUID playerId, TreasureBagType bagType, List<String> generatedLootIds);

    PlayerTreasureProgress getProgress(UUID playerId);

    record BagOpenResult(TreasureBagType bagType, List<String> generatedLootIds, List<String> newlyUnlockedIds) {}
}

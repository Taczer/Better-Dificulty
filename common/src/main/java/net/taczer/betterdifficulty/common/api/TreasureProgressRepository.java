package net.taczer.betterdifficulty.common.api;

import java.util.Map;
import java.util.UUID;

public interface TreasureProgressRepository {
    PlayerTreasureProgress getOrCreate(UUID playerId);

    Map<UUID, PlayerTreasureProgress> snapshot();

    void replaceAll(Map<UUID, PlayerTreasureProgress> data);

    void clear();
}

package net.taczer.betterdifficulty.common.service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureProgressRepository;

public final class InMemoryTreasureProgressRepository implements TreasureProgressRepository {
    private final Map<UUID, PlayerTreasureProgress> data = new HashMap<>();

    @Override
    public PlayerTreasureProgress getOrCreate(UUID playerId) {
        return this.data.computeIfAbsent(playerId, key -> new PlayerTreasureProgress());
    }

    @Override
    public Map<UUID, PlayerTreasureProgress> snapshot() {
        return new HashMap<>(this.data);
    }

    @Override
    public void replaceAll(Map<UUID, PlayerTreasureProgress> data) {
        this.data.clear();
        this.data.putAll(data);
    }

    @Override
    public void clear() {
        this.data.clear();
    }
}

package net.taczer.betterdifficulty.common.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.taczer.betterdifficulty.common.api.PlatformHooks;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureBagService;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import net.taczer.betterdifficulty.common.api.TreasureProgressRepository;

public final class DefaultTreasureBagService implements TreasureBagService {
    private final TreasureProgressRepository repository;
    private final PlatformHooks platformHooks;

    public DefaultTreasureBagService(TreasureProgressRepository repository, PlatformHooks platformHooks) {
        this.repository = repository;
        this.platformHooks = platformHooks;
    }

    @Override
    public void awardBag(UUID playerId, TreasureBagType bagType, int count) {
        // Bag inventory is handled by platform runtime, this method is for API compatibility.
    }

    @Override
    public BagOpenResult openBag(UUID playerId, TreasureBagType bagType, List<String> generatedLootIds) {
        PlayerTreasureProgress playerProgress = this.repository.getOrCreate(playerId);
        PlayerTreasureProgress.BagProgress bagProgress = playerProgress.getOrCreate(bagType);

        List<String> newlyUnlocked = new ArrayList<>();
        Set<String> newlyUnlockedSet = new HashSet<>();
        List<Integer> unlockedIndices = new ArrayList<>();

        for (int i = 0; i < generatedLootIds.size(); i++) {
            String itemId = generatedLootIds.get(i);
            int quality = 1000 - i;
            PlayerTreasureProgress.ItemProgress known = bagProgress.items().stream()
                .filter(progress -> Objects.equals(progress.itemId(), itemId))
                .findFirst()
                .orElseGet(() -> {
                    PlayerTreasureProgress.ItemProgress created = new PlayerTreasureProgress.ItemProgress(itemId, false, quality);
                    bagProgress.items().add(created);
                    return created;
                });

            if (!known.unlocked()) {
                known.setUnlocked(true);
                newlyUnlocked.add(itemId);
                newlyUnlockedSet.add(itemId);
            }
        }

        bagProgress.items().sort(Comparator.comparingInt(PlayerTreasureProgress.ItemProgress::quality).reversed());
        for (int i = 0; i < bagProgress.items().size(); i++) {
            if (bagProgress.items().get(i).unlocked() && newlyUnlockedSet.contains(bagProgress.items().get(i).itemId())) {
                unlockedIndices.add(i);
            }
        }

        this.platformHooks.markWorldStateDirty();
        this.platformHooks.sendTreasureProgressSync(playerId, bagType, bagProgress, unlockedIndices.stream().mapToInt(Integer::intValue).toArray());

        return new BagOpenResult(bagType, List.copyOf(generatedLootIds), List.copyOf(newlyUnlocked));
    }

    @Override
    public PlayerTreasureProgress getProgress(UUID playerId) {
        return this.repository.getOrCreate(playerId);
    }
}

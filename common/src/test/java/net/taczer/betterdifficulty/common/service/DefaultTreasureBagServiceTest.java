package net.taczer.betterdifficulty.common.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.taczer.betterdifficulty.common.api.PlatformHooks;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import org.junit.jupiter.api.Test;

class DefaultTreasureBagServiceTest {
    @Test
    void unlocksOnlyNewLootAndSortsByQuality() {
        InMemoryTreasureProgressRepository repository = new InMemoryTreasureProgressRepository();
        AtomicInteger dirtyCalls = new AtomicInteger();
        AtomicInteger syncCalls = new AtomicInteger();

        PlatformHooks hooks = new PlatformHooks() {
            @Override
            public void markWorldStateDirty() {
                dirtyCalls.incrementAndGet();
            }

            @Override
            public void sendTreasureProgressSync(UUID playerId, TreasureBagType bagType, PlayerTreasureProgress.BagProgress bagProgress, int[] newlyUnlockedIndices) {
                syncCalls.incrementAndGet();
            }
        };

        DefaultTreasureBagService service = new DefaultTreasureBagService(repository, hooks);
        UUID playerId = UUID.randomUUID();

        var first = service.openBag(playerId, TreasureBagType.WITHER, List.of("minecraft:diamond", "minecraft:gold_ingot"));
        assertEquals(2, first.newlyUnlockedIds().size());
        assertTrue(first.newlyUnlockedIds().contains("minecraft:diamond"));
        assertTrue(first.newlyUnlockedIds().contains("minecraft:gold_ingot"));

        var second = service.openBag(playerId, TreasureBagType.WITHER, List.of("minecraft:diamond", "minecraft:emerald"));
        assertEquals(List.of("minecraft:emerald"), second.newlyUnlockedIds());

        PlayerTreasureProgress.BagProgress progress = service.getProgress(playerId).bags().get(TreasureBagType.WITHER);
        assertEquals(3, progress.items().size());
        assertEquals("minecraft:diamond", progress.items().get(0).itemId());
        assertEquals("minecraft:gold_ingot", progress.items().get(1).itemId());
        assertEquals("minecraft:emerald", progress.items().get(2).itemId());
        assertEquals(2, dirtyCalls.get());
        assertEquals(2, syncCalls.get());
    }
}

package net.taczer.betterdifficulty.common.treasure;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;

public final class TreasureBagRoller {
    public static <T> Map<T, Integer> roll(int rolls, List<RollEntry<T>> entries, RandomSource random) {
        if (rolls <= 0 || entries.isEmpty()) {
            return Map.of();
        }

        int totalWeight = entries.stream().mapToInt(RollEntry::weight).sum();
        if (totalWeight <= 0) {
            return Map.of();
        }

        Map<T, Integer> amounts = new LinkedHashMap<>();
        for (int roll = 0; roll < rolls; roll++) {
            RollEntry<T> selected = pickWeighted(entries, totalWeight, random);
            if (selected == null) {
                continue;
            }
            if ((random.nextDouble() * 100.0d) > selected.chance()) {
                continue;
            }
            int count = selected.minCount() + random.nextInt(selected.maxCount() - selected.minCount() + 1);
            if (count <= 0) {
                continue;
            }
            amounts.merge(selected.value(), count, Integer::sum);
        }

        return amounts;
    }

    private static <T> RollEntry<T> pickWeighted(List<RollEntry<T>> entries, int totalWeight, RandomSource random) {
        int ticket = random.nextInt(totalWeight);
        int current = 0;
        for (RollEntry<T> entry : entries) {
            current += entry.weight();
            if (ticket < current) {
                return entry;
            }
        }
        return null;
    }

    public record RollEntry<T>(T value, int weight, double chance, int minCount, int maxCount) {}

    private TreasureBagRoller() {}
}

package net.taczer.betterdifficulty.common.treasure;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.taczer.betterdifficulty.common.api.TreasureBagType;

public final class TreasureBagDropEngine {
    public static Map<TreasureBagType, ResolvedBagFile> resolveAll(
        Map<TreasureBagType, TreasureBagDropConfigFiles.BagFile> bagFiles,
        Consumer<String> warningSink
    ) {
        Map<TreasureBagType, ResolvedBagFile> resolved = new EnumMap<>(TreasureBagType.class);
        for (Map.Entry<TreasureBagType, TreasureBagDropConfigFiles.BagFile> bagEntry : bagFiles.entrySet()) {
            TreasureBagType bagType = bagEntry.getKey();
            TreasureBagDropConfigFiles.BagFile bagFile = bagEntry.getValue();
            List<ResolvedEntry> entries = new ArrayList<>();

            for (TreasureBagDropConfigFiles.Entry entry : bagFile.entries()) {
                ResourceLocation itemId = ResourceLocation.tryParse(entry.item());
                if (itemId == null) {
                    warningSink.accept("Invalid item id '" + entry.item() + "' in bag " + bagType.idPath() + ". Entry skipped.");
                    continue;
                }

                Item item = BuiltInRegistries.ITEM.get(itemId);
                if (item == Items.AIR) {
                    warningSink.accept("Unknown item '" + entry.item() + "' in bag " + bagType.idPath() + ". Entry skipped.");
                    continue;
                }
                entries.add(new ResolvedEntry(item, itemId, entry.weight(), entry.chance(), entry.minCount(), entry.maxCount()));
            }

            if (entries.isEmpty()) {
                warningSink.accept("Bag " + bagType.idPath() + " has no valid runtime entries. Built-in fallback will be used.");
                continue;
            }

            resolved.put(bagType, new ResolvedBagFile(bagFile.version(), bagFile.rolls(), List.copyOf(entries)));
        }

        return resolved;
    }

    public static List<ItemStack> generate(ResolvedBagFile bagFile, RandomSource random) {
        if (bagFile.rolls() <= 0 || bagFile.entries().isEmpty()) {
            return List.of();
        }
        List<TreasureBagRoller.RollEntry<Item>> rollEntries = bagFile.entries().stream()
            .map(entry -> new TreasureBagRoller.RollEntry<>(entry.item(), entry.weight(), entry.chance(), entry.minCount(), entry.maxCount()))
            .toList();
        Map<Item, Integer> amounts = new LinkedHashMap<>(TreasureBagRoller.roll(bagFile.rolls(), rollEntries, random));

        List<ItemStack> generated = new ArrayList<>();
        for (Map.Entry<Item, Integer> stackEntry : amounts.entrySet()) {
            Item item = stackEntry.getKey();
            int remaining = stackEntry.getValue();
            int maxSize = Math.max(1, item.getDefaultMaxStackSize());
            while (remaining > 0) {
                int split = Math.min(remaining, maxSize);
                generated.add(new ItemStack(item, split));
                remaining -= split;
            }
        }

        return generated;
    }

    public record ResolvedEntry(Item item, ResourceLocation itemId, int weight, double chance, int minCount, int maxCount) {}

    public record ResolvedBagFile(int version, int rolls, List<ResolvedEntry> entries) {}

    private TreasureBagDropEngine() {}
}

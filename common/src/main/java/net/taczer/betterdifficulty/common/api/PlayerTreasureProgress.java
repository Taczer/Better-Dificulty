package net.taczer.betterdifficulty.common.api;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class PlayerTreasureProgress {
    private final Map<TreasureBagType, BagProgress> bags = new EnumMap<>(TreasureBagType.class);

    public BagProgress getOrCreate(TreasureBagType bagType) {
        return this.bags.computeIfAbsent(bagType, key -> new BagProgress());
    }

    public Map<TreasureBagType, BagProgress> bags() {
        return this.bags;
    }

    public static final class BagProgress {
        private final List<ItemProgress> items = new ArrayList<>();

        public List<ItemProgress> items() {
            return this.items;
        }
    }

    public static final class ItemProgress {
        private String itemId;
        private boolean unlocked;
        private int quality;

        public ItemProgress() {}

        public ItemProgress(String itemId, boolean unlocked, int quality) {
            this.itemId = itemId;
            this.unlocked = unlocked;
            this.quality = quality;
        }

        public String itemId() {
            return itemId;
        }

        public void setItemId(String itemId) {
            this.itemId = itemId;
        }

        public boolean unlocked() {
            return unlocked;
        }

        public void setUnlocked(boolean unlocked) {
            this.unlocked = unlocked;
        }

        public int quality() {
            return quality;
        }

        public void setQuality(int quality) {
            this.quality = quality;
        }
    }
}

package net.taczer.betterdifficulty.fabric;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureBagType;

public final class FabricDifficultySavedData extends SavedData {
    private static final String DATA_NAME = BetterDifficultyFabricEntrypoint.MOD_ID + "_state";
    private static final String TAG_GLOBAL_STAGE = "global_stage";
    private static final String TAG_BLOOD_MOON = "blood_moon_active";
    private static final String TAG_BLOOD_MOON_SCHEDULED_NEXT_NIGHT = "blood_moon_scheduled_for_next_night";
    private static final String TAG_FORCE_BLOOD_MOON_LEGACY = "force_blood_moon";
    private static final String TAG_BLOOD_MOON_LAST_ROLL_DAY = "blood_moon_last_roll_day";
    private static final String TAG_PLAYER_STAGES = "player_stages";
    private static final String TAG_TREASURE_PROGRESS = "treasure_progress";
    private static final String TAG_FISHING_COUNTER = "fishing_counter";
    private static final String TAG_PLAYER_ID = "player";
    private static final String TAG_STAGE = "stage";
    private static final String TAG_COUNTER = "counter";
    private static final String TAG_BAGS = "bags";
    private static final String TAG_BAG = "bag";
    private static final String TAG_ITEMS = "items";
    private static final String TAG_ITEM_ID = "item_id";
    private static final String TAG_UNLOCKED = "unlocked";
    private static final String TAG_QUALITY = "quality";

    private static final Factory<FabricDifficultySavedData> FACTORY = new Factory<>(
        FabricDifficultySavedData::new,
        FabricDifficultySavedData::load,
        DataFixTypes.LEVEL
    );

    private FabricDifficultySavedData() {}

    public static FabricDifficultySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static FabricDifficultySavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        FabricDifficultySavedData data = new FabricDifficultySavedData();
        data.readIntoRuntime(tag);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString(TAG_GLOBAL_STAGE, FabricDifficultyRuntime.WORLD_STATE.globalStage().name());
        tag.putBoolean(TAG_BLOOD_MOON, FabricDifficultyRuntime.WORLD_STATE.bloodMoonActive());
        tag.putBoolean(TAG_BLOOD_MOON_SCHEDULED_NEXT_NIGHT, FabricDifficultyRuntime.WORLD_STATE.bloodMoonScheduledForNextNight());
        tag.putLong(TAG_BLOOD_MOON_LAST_ROLL_DAY, FabricDifficultyRuntime.WORLD_STATE.bloodMoonLastRollDay());
        tag.put(TAG_PLAYER_STAGES, savePlayerStages());
        tag.put(TAG_TREASURE_PROGRESS, saveTreasureProgress());
        tag.put(TAG_FISHING_COUNTER, saveFishingCounter());
        return tag;
    }

    private void readIntoRuntime(CompoundTag tag) {
        FabricDifficultyRuntime.resetState();
        FabricDifficultyRuntime.WORLD_STATE.globalStage(readStage(tag.getString(TAG_GLOBAL_STAGE), GameStage.NORMAL));
        FabricDifficultyRuntime.WORLD_STATE.bloodMoonActive(tag.getBoolean(TAG_BLOOD_MOON));
        boolean scheduled = tag.contains(TAG_BLOOD_MOON_SCHEDULED_NEXT_NIGHT)
            ? tag.getBoolean(TAG_BLOOD_MOON_SCHEDULED_NEXT_NIGHT)
            : tag.getBoolean(TAG_FORCE_BLOOD_MOON_LEGACY);
        FabricDifficultyRuntime.WORLD_STATE.bloodMoonScheduledForNextNight(scheduled);
        FabricDifficultyRuntime.WORLD_STATE.bloodMoonLastRollDay(tag.contains(TAG_BLOOD_MOON_LAST_ROLL_DAY) ? tag.getLong(TAG_BLOOD_MOON_LAST_ROLL_DAY) : -1L);
        loadPlayerStages(tag);
        loadTreasureProgress(tag);
        loadFishingCounter(tag);
    }

    private static ListTag savePlayerStages() {
        ListTag stages = new ListTag();
        for (Map.Entry<UUID, GameStage> entry : FabricDifficultyRuntime.WORLD_STATE.playerStages().entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID(TAG_PLAYER_ID, entry.getKey());
            playerTag.putString(TAG_STAGE, entry.getValue().name());
            stages.add(playerTag);
        }
        return stages;
    }

    private static ListTag saveTreasureProgress() {
        ListTag players = new ListTag();
        for (Map.Entry<UUID, PlayerTreasureProgress> entry : FabricDifficultyRuntime.TREASURE_REPOSITORY.snapshot().entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID(TAG_PLAYER_ID, entry.getKey());
            ListTag bags = new ListTag();

            for (Map.Entry<TreasureBagType, PlayerTreasureProgress.BagProgress> bagEntry : entry.getValue().bags().entrySet()) {
                CompoundTag bagTag = new CompoundTag();
                bagTag.putString(TAG_BAG, bagEntry.getKey().name());
                ListTag items = new ListTag();

                for (PlayerTreasureProgress.ItemProgress item : bagEntry.getValue().items()) {
                    if (item.itemId() == null || item.itemId().isBlank()) {
                        continue;
                    }
                    CompoundTag itemTag = new CompoundTag();
                    itemTag.putString(TAG_ITEM_ID, item.itemId());
                    itemTag.putBoolean(TAG_UNLOCKED, item.unlocked());
                    itemTag.putInt(TAG_QUALITY, item.quality());
                    items.add(itemTag);
                }

                bagTag.put(TAG_ITEMS, items);
                bags.add(bagTag);
            }

            playerTag.put(TAG_BAGS, bags);
            players.add(playerTag);
        }
        return players;
    }

    private static ListTag saveFishingCounter() {
        ListTag counters = new ListTag();
        for (Map.Entry<UUID, Integer> entry : FabricDifficultyRuntime.FISHING_COUNTER.entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID(TAG_PLAYER_ID, entry.getKey());
            playerTag.putInt(TAG_COUNTER, entry.getValue());
            counters.add(playerTag);
        }
        return counters;
    }

    private static void loadPlayerStages(CompoundTag rootTag) {
        ListTag playerStages = rootTag.getList(TAG_PLAYER_STAGES, Tag.TAG_COMPOUND);
        for (int i = 0; i < playerStages.size(); i++) {
            CompoundTag entry = playerStages.getCompound(i);
            if (!entry.hasUUID(TAG_PLAYER_ID)) {
                continue;
            }
            UUID playerId = entry.getUUID(TAG_PLAYER_ID);
            GameStage stage = readStage(entry.getString(TAG_STAGE), GameStage.NORMAL);
            FabricDifficultyRuntime.WORLD_STATE.playerStages().put(playerId, stage);
        }
    }

    private static void loadTreasureProgress(CompoundTag rootTag) {
        ListTag players = rootTag.getList(TAG_TREASURE_PROGRESS, Tag.TAG_COMPOUND);
        Map<UUID, PlayerTreasureProgress> loaded = new HashMap<>();

        for (int i = 0; i < players.size(); i++) {
            CompoundTag playerTag = players.getCompound(i);
            if (!playerTag.hasUUID(TAG_PLAYER_ID)) {
                continue;
            }

            UUID playerId = playerTag.getUUID(TAG_PLAYER_ID);
            PlayerTreasureProgress progress = new PlayerTreasureProgress();
            ListTag bags = playerTag.getList(TAG_BAGS, Tag.TAG_COMPOUND);

            for (int bagIndex = 0; bagIndex < bags.size(); bagIndex++) {
                CompoundTag bagTag = bags.getCompound(bagIndex);
                TreasureBagType bagType = readBagType(bagTag.getString(TAG_BAG));
                PlayerTreasureProgress.BagProgress bagProgress = progress.getOrCreate(bagType);
                ListTag items = bagTag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);

                for (int itemIndex = 0; itemIndex < items.size(); itemIndex++) {
                    CompoundTag itemTag = items.getCompound(itemIndex);
                    String itemId = itemTag.getString(TAG_ITEM_ID);
                    if (itemId.isBlank()) {
                        continue;
                    }
                    boolean unlocked = itemTag.getBoolean(TAG_UNLOCKED);
                    int quality = itemTag.getInt(TAG_QUALITY);
                    bagProgress.items().add(new PlayerTreasureProgress.ItemProgress(itemId, unlocked, quality));
                }
            }

            loaded.put(playerId, progress);
        }

        FabricDifficultyRuntime.TREASURE_REPOSITORY.replaceAll(loaded);
    }

    private static void loadFishingCounter(CompoundTag rootTag) {
        ListTag counters = rootTag.getList(TAG_FISHING_COUNTER, Tag.TAG_COMPOUND);
        for (int i = 0; i < counters.size(); i++) {
            CompoundTag entry = counters.getCompound(i);
            if (!entry.hasUUID(TAG_PLAYER_ID)) {
                continue;
            }
            UUID playerId = entry.getUUID(TAG_PLAYER_ID);
            FabricDifficultyRuntime.FISHING_COUNTER.put(playerId, Math.max(0, entry.getInt(TAG_COUNTER)));
        }
    }

    private static GameStage readStage(String rawStage, GameStage fallback) {
        try {
            return GameStage.valueOf(rawStage);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private static TreasureBagType readBagType(String rawType) {
        try {
            return TreasureBagType.valueOf(rawType);
        } catch (IllegalArgumentException ignored) {
            return TreasureBagType.ANGLER;
        }
    }
}

package net.taczer.betterdifficulty.fabric;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureBagType;

public final class FabricDifficultySavedData extends SavedData {
    // File of the 1.21.1 builds in the world's data folder; 26.1 keeps saved data under data/<namespace>/.
    private static final String LEGACY_FILE_NAME = BetterDifficultyFabricEntrypoint.MOD_ID + "_state.dat";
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

    private static final SavedDataType<FabricDifficultySavedData> TYPE = new SavedDataType<>(
        Identifier.fromNamespaceAndPath("betterdifficulty", "state"),
        FabricDifficultySavedData::new,
        CompoundTag.CODEC.xmap(FabricDifficultySavedData::load, FabricDifficultySavedData::save),
        DataFixTypes.LEVEL
    );

    private FabricDifficultySavedData() {}

    public static FabricDifficultySavedData get(MinecraftServer server) {
        migrateLegacyFile(server);
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Worlds updated from 1.21.1 keep their stage, Blood Moon and bag progress. */
    private static void migrateLegacyFile(MinecraftServer server) {
        Path dataFolder = server.getWorldPath(LevelResource.DATA);
        Path legacy = dataFolder.resolve(LEGACY_FILE_NAME);
        if (!Files.exists(legacy)) {
            return;
        }
        Path current = TYPE.id().withSuffix(".dat").resolveAgainst(dataFolder);
        if (Files.exists(current)) {
            return;
        }
        try {
            Files.createDirectories(current.getParent());
            Files.move(legacy, current);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not move " + legacy + " to " + current, exception);
        }
    }

    private static FabricDifficultySavedData load(CompoundTag tag) {
        FabricDifficultySavedData data = new FabricDifficultySavedData();
        data.readIntoRuntime(tag);
        return data;
    }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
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
        FabricDifficultyRuntime.WORLD_STATE.globalStage(readStage(tag.getStringOr(TAG_GLOBAL_STAGE, ""), GameStage.NORMAL));
        FabricDifficultyRuntime.WORLD_STATE.bloodMoonActive(tag.getBooleanOr(TAG_BLOOD_MOON, false));
        boolean scheduled = tag.contains(TAG_BLOOD_MOON_SCHEDULED_NEXT_NIGHT)
            ? tag.getBooleanOr(TAG_BLOOD_MOON_SCHEDULED_NEXT_NIGHT, false)
            : tag.getBooleanOr(TAG_FORCE_BLOOD_MOON_LEGACY, false);
        FabricDifficultyRuntime.WORLD_STATE.bloodMoonScheduledForNextNight(scheduled);
        FabricDifficultyRuntime.WORLD_STATE.bloodMoonLastRollDay(tag.getLongOr(TAG_BLOOD_MOON_LAST_ROLL_DAY, -1L));
        loadPlayerStages(tag);
        loadTreasureProgress(tag);
        loadFishingCounter(tag);
    }

    private static ListTag savePlayerStages() {
        ListTag stages = new ListTag();
        for (Map.Entry<UUID, GameStage> entry : FabricDifficultyRuntime.WORLD_STATE.playerStages().entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.store(TAG_PLAYER_ID, UUIDUtil.CODEC, entry.getKey());
            playerTag.putString(TAG_STAGE, entry.getValue().name());
            stages.add(playerTag);
        }
        return stages;
    }

    private static ListTag saveTreasureProgress() {
        ListTag players = new ListTag();
        for (Map.Entry<UUID, PlayerTreasureProgress> entry : FabricDifficultyRuntime.TREASURE_REPOSITORY.snapshot().entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.store(TAG_PLAYER_ID, UUIDUtil.CODEC, entry.getKey());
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
            playerTag.store(TAG_PLAYER_ID, UUIDUtil.CODEC, entry.getKey());
            playerTag.putInt(TAG_COUNTER, entry.getValue());
            counters.add(playerTag);
        }
        return counters;
    }

    private static void loadPlayerStages(CompoundTag rootTag) {
        ListTag playerStages = rootTag.getListOrEmpty(TAG_PLAYER_STAGES);
        for (int i = 0; i < playerStages.size(); i++) {
            CompoundTag entry = playerStages.getCompoundOrEmpty(i);
            UUID playerId = entry.read(TAG_PLAYER_ID, UUIDUtil.CODEC).orElse(null);
            if (playerId == null) {
                continue;
            }
            GameStage stage = readStage(entry.getStringOr(TAG_STAGE, ""), GameStage.NORMAL);
            FabricDifficultyRuntime.WORLD_STATE.playerStages().put(playerId, stage);
        }
    }

    private static void loadTreasureProgress(CompoundTag rootTag) {
        ListTag players = rootTag.getListOrEmpty(TAG_TREASURE_PROGRESS);
        Map<UUID, PlayerTreasureProgress> loaded = new HashMap<>();

        for (int i = 0; i < players.size(); i++) {
            CompoundTag playerTag = players.getCompoundOrEmpty(i);
            UUID playerId = playerTag.read(TAG_PLAYER_ID, UUIDUtil.CODEC).orElse(null);
            if (playerId == null) {
                continue;
            }

            PlayerTreasureProgress progress = new PlayerTreasureProgress();
            ListTag bags = playerTag.getListOrEmpty(TAG_BAGS);

            for (int bagIndex = 0; bagIndex < bags.size(); bagIndex++) {
                CompoundTag bagTag = bags.getCompoundOrEmpty(bagIndex);
                TreasureBagType bagType = readBagType(bagTag.getStringOr(TAG_BAG, ""));
                PlayerTreasureProgress.BagProgress bagProgress = progress.getOrCreate(bagType);
                ListTag items = bagTag.getListOrEmpty(TAG_ITEMS);

                for (int itemIndex = 0; itemIndex < items.size(); itemIndex++) {
                    CompoundTag itemTag = items.getCompoundOrEmpty(itemIndex);
                    String itemId = itemTag.getStringOr(TAG_ITEM_ID, "");
                    if (itemId.isBlank()) {
                        continue;
                    }
                    boolean unlocked = itemTag.getBooleanOr(TAG_UNLOCKED, false);
                    int quality = itemTag.getIntOr(TAG_QUALITY, 0);
                    bagProgress.items().add(new PlayerTreasureProgress.ItemProgress(itemId, unlocked, quality));
                }
            }

            loaded.put(playerId, progress);
        }

        FabricDifficultyRuntime.TREASURE_REPOSITORY.replaceAll(loaded);
    }

    private static void loadFishingCounter(CompoundTag rootTag) {
        ListTag counters = rootTag.getListOrEmpty(TAG_FISHING_COUNTER);
        for (int i = 0; i < counters.size(); i++) {
            CompoundTag entry = counters.getCompoundOrEmpty(i);
            UUID playerId = entry.read(TAG_PLAYER_ID, UUIDUtil.CODEC).orElse(null);
            if (playerId == null) {
                continue;
            }
            FabricDifficultyRuntime.FISHING_COUNTER.put(playerId, Math.max(0, entry.getIntOr(TAG_COUNTER, 0)));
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

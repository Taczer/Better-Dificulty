package net.taczer.betterdifficulty.fabric;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.taczer.betterdifficulty.common.api.DifficultyStageService;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureBagService;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonAnnounce;
import net.taczer.betterdifficulty.common.config.DifficultyConfig;
import net.taczer.betterdifficulty.common.config.DifficultyConfigFiles;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonSpecialSpawns;
import net.taczer.betterdifficulty.common.service.DefaultDifficultyStageService;
import net.taczer.betterdifficulty.common.service.DefaultTreasureBagService;
import net.taczer.betterdifficulty.common.service.InMemoryTreasureProgressRepository;
import net.taczer.betterdifficulty.common.state.WorldStateStore;
import net.taczer.betterdifficulty.common.treasure.TreasureBagDropConfigFiles;
import net.taczer.betterdifficulty.common.treasure.TreasureBagDropEngine;

public final class FabricDifficultyRuntime {
    public static final DifficultyConfig CONFIG = new DifficultyConfig();
    public static final WorldStateStore WORLD_STATE = new WorldStateStore();
    public static final InMemoryTreasureProgressRepository TREASURE_REPOSITORY = new InMemoryTreasureProgressRepository();
    public static final FabricPlatformHooks PLATFORM_HOOKS = new FabricPlatformHooks();
    public static final DifficultyStageService STAGE_SERVICE = new DefaultDifficultyStageService(WORLD_STATE, PLATFORM_HOOKS);
    public static final TreasureBagService TREASURE_SERVICE = new DefaultTreasureBagService(TREASURE_REPOSITORY, PLATFORM_HOOKS);

    public static final Map<UUID, Integer> FISHING_COUNTER = new HashMap<>();
    public static final Map<UUID, Integer> LAST_FISH_CAUGHT = new HashMap<>();
    public static final Map<TreasureBagType, Integer> BAG_STACK_AWARDS = new EnumMap<>(TreasureBagType.class);
    public static final Map<TreasureBagType, TreasureBagDropEngine.ResolvedBagFile> CUSTOM_TREASURE_BAG_FILES = new EnumMap<>(TreasureBagType.class);
    public static final Map<UUID, Map<TreasureBagType, ProgressSnapshot>> CLIENT_PROGRESS = new HashMap<>();
    public static final Map<Integer, Long> REWARDED_RAIDS = new HashMap<>();
    private static MinecraftServer server;

    static {
        for (TreasureBagType type : TreasureBagType.values()) {
            BAG_STACK_AWARDS.put(type, 1);
        }
    }

    public static GameStage stageForPlayer(UUID playerId) {
        return STAGE_SERVICE.getPlayerStage(playerId);
    }

    public static PlayerTreasureProgress playerProgress(UUID playerId) {
        return TREASURE_SERVICE.getProgress(playerId);
    }

    public static void bindServer(MinecraftServer minecraftServer) {
        server = minecraftServer;
        resetState();
        reloadDifficultyConfig();
        reloadTreasureBagConfigs();
    }

    public static void unbindServer() {
        server = null;
        resetState();
    }

    public static MinecraftServer server() {
        return server;
    }

    public static void markDataDirty() {
        MinecraftServer minecraftServer = server;
        if (minecraftServer == null) {
            return;
        }
        FabricDifficultySavedData.get(minecraftServer).setDirty();
    }

    public static void resetState() {
        WORLD_STATE.globalStage(GameStage.NORMAL);
        WORLD_STATE.playerStages().clear();
        WORLD_STATE.bloodMoonActive(false);
        WORLD_STATE.bloodMoonScheduledForNextNight(false);
        WORLD_STATE.bloodMoonLastRollDay(-1L);
        BloodMoonSpecialSpawns.clearParseCache();
        TREASURE_REPOSITORY.clear();
        FISHING_COUNTER.clear();
        LAST_FISH_CAUGHT.clear();
        CUSTOM_TREASURE_BAG_FILES.clear();
        CLIENT_PROGRESS.clear();
        REWARDED_RAIDS.clear();
    }

    public static ReloadResult reloadTreasureBagConfigs() {
        // Also refresh Blood Moon SNBT parser cache so runtime config edits apply without restart.
        BloodMoonSpecialSpawns.clearParseCache();
        Path root = FabricLoader.getInstance().getConfigDir().resolve(BetterDifficultyFabricEntrypoint.MOD_ID).resolve("treasure_bags");
        TreasureBagDropConfigFiles.LoadResult loadResult = TreasureBagDropConfigFiles.loadAll(root, message -> BetterDifficultyFabricEntrypoint.LOGGER.warn("[TreasureBags] {}", message));
        Map<TreasureBagType, TreasureBagDropEngine.ResolvedBagFile> resolved = TreasureBagDropEngine.resolveAll(
            loadResult.bagFiles(),
            message -> BetterDifficultyFabricEntrypoint.LOGGER.warn("[TreasureBags] {}", message)
        );

        CUSTOM_TREASURE_BAG_FILES.clear();
        CUSTOM_TREASURE_BAG_FILES.putAll(resolved);
        return new ReloadResult(loadResult.rootDirectory(), loadResult.loadedFiles(), loadResult.createdFiles(), loadResult.warningCount(), resolved.size());
    }

    public static ConfigReloadResult reloadDifficultyConfig() {
        boolean wasEnabled = CONFIG.bloodMoon.enabled;
        boolean wasActive = WORLD_STATE.bloodMoonActive();
        Path root = FabricLoader.getInstance().getConfigDir().resolve(BetterDifficultyFabricEntrypoint.MOD_ID);
        Path file = root.resolve(DifficultyConfigFiles.FILE_NAME);
        DifficultyConfigFiles.LoadResult result = DifficultyConfigFiles.load(file, CONFIG, message -> BetterDifficultyFabricEntrypoint.LOGGER.warn("[Config] {}", message));
        BloodMoonSpecialSpawns.clearParseCache();

        boolean bloodMoonStopped = false;
        MinecraftServer minecraftServer = server;
        if (wasActive && wasEnabled && !CONFIG.bloodMoon.enabled) {
            WORLD_STATE.bloodMoonActive(false);
            PLATFORM_HOOKS.markWorldStateDirty();
            bloodMoonStopped = true;
            if (minecraftServer != null) {
                minecraftServer.getPlayerList().broadcastSystemMessage(BloodMoonAnnounce.ended(), false);
                FabricNetworking.broadcastBloodMoonState(minecraftServer);
            }
        }

        return new ConfigReloadResult(result.filePath(), result.created(), result.warningCount(), bloodMoonStopped);
    }

    public static void updateClientSnapshot(UUID playerId, TreasureBagType bagType, PlayerTreasureProgress.BagProgress progress) {
        int unlocked = (int) progress.items().stream().filter(PlayerTreasureProgress.ItemProgress::unlocked).count();
        int total = progress.items().size();
        updateClientSnapshot(playerId, bagType, unlocked, total);
    }

    public static void updateClientSnapshot(UUID playerId, TreasureBagType bagType, int unlocked, int total) {
        CLIENT_PROGRESS
            .computeIfAbsent(playerId, key -> new EnumMap<>(TreasureBagType.class))
            .put(bagType, new ProgressSnapshot(unlocked, total));
    }

    public record ProgressSnapshot(int unlocked, int total) {}

    public record ReloadResult(Path rootDirectory, int loadedFiles, int createdFiles, int warningCount, int activeBagFiles) {}

    public record ConfigReloadResult(Path filePath, boolean created, int warningCount, boolean bloodMoonStopped) {}

    private FabricDifficultyRuntime() {}
}

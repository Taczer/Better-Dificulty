package net.taczer.betterdifficulty.common;

import com.mojang.logging.LogUtils;
import net.taczer.betterdifficulty.common.api.DifficultyStageService;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.config.DifficultyConfig;
import net.taczer.betterdifficulty.common.state.WorldStateStore;
import org.slf4j.Logger;

public final class BetterDifficultyCommonBootstrap {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean initialized;
    private static DifficultyConfig config = new DifficultyConfig();
    private static DifficultyStageService stages;
    private static WorldStateStore worldState = new WorldStateStore();

    /**
     * Each loader passes its runtime objects, so common code that is reached from vanilla code (mixins) can read the
     * current config, game stage and Blood Moon state. The objects are mutated in place on reload, never replaced.
     */
    public static void init(String platform, DifficultyConfig config, DifficultyStageService stages, WorldStateStore worldState) {
        if (initialized) {
            return;
        }
        initialized = true;
        BetterDifficultyCommonBootstrap.config = config;
        BetterDifficultyCommonBootstrap.stages = stages;
        BetterDifficultyCommonBootstrap.worldState = worldState;
        LOGGER.info("BetterDifficulty common bootstrap initialized on {}", platform);
    }

    public static DifficultyConfig config() {
        return config;
    }

    public static GameStage globalStage() {
        return stages == null ? GameStage.NORMAL : stages.getGlobalStage();
    }

    public static boolean bloodMoonActive() {
        return worldState.bloodMoonActive();
    }

    private BetterDifficultyCommonBootstrap() {}
}

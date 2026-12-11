package net.taczer.betterdifficulty.common.service;

import java.util.Map;
import java.util.UUID;
import net.taczer.betterdifficulty.common.api.DifficultyStageService;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.api.PlatformHooks;
import net.taczer.betterdifficulty.common.state.WorldStateStore;

public final class DefaultDifficultyStageService implements DifficultyStageService {
    private final WorldStateStore stateStore;
    private final PlatformHooks platformHooks;

    public DefaultDifficultyStageService(WorldStateStore stateStore, PlatformHooks platformHooks) {
        this.stateStore = stateStore;
        this.platformHooks = platformHooks;
    }

    @Override
    public GameStage getGlobalStage() {
        return this.stateStore.globalStage();
    }

    @Override
    public GameStage getPlayerStage(UUID playerId) {
        return this.stateStore.playerStages().getOrDefault(playerId, this.getGlobalStage());
    }

    @Override
    public void setGlobalStage(GameStage stage) {
        this.stateStore.globalStage(stage);
        this.platformHooks.markWorldStateDirty();
    }

    @Override
    public void setPlayerStage(UUID playerId, GameStage stage) {
        this.stateStore.playerStages().put(playerId, stage);
        this.platformHooks.markWorldStateDirty();
    }

    @Override
    public boolean increaseGlobalStage(GameStage stage) {
        if (this.getGlobalStage().atLeast(stage)) {
            return false;
        }
        this.setGlobalStage(stage);
        return true;
    }

    @Override
    public boolean increasePlayerStage(UUID playerId, GameStage stage) {
        if (this.getPlayerStage(playerId).atLeast(stage)) {
            return false;
        }
        this.setPlayerStage(playerId, stage);
        return true;
    }

    public Map<UUID, GameStage> playerStages() {
        return this.stateStore.playerStages();
    }
}

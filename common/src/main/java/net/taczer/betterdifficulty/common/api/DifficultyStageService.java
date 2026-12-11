package net.taczer.betterdifficulty.common.api;

import java.util.UUID;

public interface DifficultyStageService {
    GameStage getGlobalStage();

    GameStage getPlayerStage(UUID playerId);

    void setGlobalStage(GameStage stage);

    void setPlayerStage(UUID playerId, GameStage stage);

    boolean increaseGlobalStage(GameStage stage);

    boolean increasePlayerStage(UUID playerId, GameStage stage);
}

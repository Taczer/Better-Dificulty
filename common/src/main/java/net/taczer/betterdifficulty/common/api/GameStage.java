package net.taczer.betterdifficulty.common.api;

public enum GameStage {
    NORMAL,
    EXPERT,
    MASTER;

    public boolean atLeast(GameStage other) {
        return this.ordinal() >= other.ordinal();
    }
}

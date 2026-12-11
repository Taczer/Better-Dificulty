package net.taczer.betterdifficulty.common.api;

import net.taczer.betterdifficulty.common.config.DifficultyConfig;

public interface DifficultyFeature {
    String id();

    default void configure(DifficultyConfig config) {}

    default boolean isEnabled(DifficultyConfig config) {
        return true;
    }
}

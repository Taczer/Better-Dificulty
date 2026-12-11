package net.taczer.betterdifficulty.common.bloodmoon;

import net.taczer.betterdifficulty.common.config.DifficultyConfig;
import net.taczer.betterdifficulty.common.state.WorldStateStore;

/** Values sent to clients so visuals match schedule + config. */
public record BloodMoonSyncView(boolean active, float clientTint, long scheduleStart, long scheduleEnd) {
    public static BloodMoonSyncView from(DifficultyConfig config, WorldStateStore worldState) {
        DifficultyConfig.BloodMoon bm = config.bloodMoon;
        boolean active = bm.enabled && worldState.bloodMoonActive();
        return new BloodMoonSyncView(active, bm.clientVisualIntensity, bm.startTime, bm.endTime);
    }
}

package net.taczer.betterdifficulty.common.bloodmoon;

import java.util.Optional;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;
import net.taczer.betterdifficulty.common.config.DifficultyConfig;
import net.taczer.betterdifficulty.common.state.WorldStateStore;

public final class BloodMoonSchedule {
    static final long DAY_LENGTH = 24000L;
    static final long NIGHT_START_TIME = 12000L;
    static final long NIGHT_START_WINDOW_TICKS = 20L;

    public enum Transition {
        STARTED,
        STOPPED
    }

    private BloodMoonSchedule() {}

    /**
     * Run once per server tick (e.g. end of tick). Mutates {@link WorldStateStore#bloodMoonActive(boolean)} when the
     * schedule triggers or ends.
     *
     * @return {@link Transition#STARTED} / {@link Transition#STOPPED} when callers should broadcast state to clients.
     */
    public static Optional<Transition> tick(MinecraftServer server, DifficultyConfig config, WorldStateStore worldState) {
        if (!config.bloodMoon.enabled) {
            if (worldState.bloodMoonActive()) {
                worldState.bloodMoonActive(false);
                return Optional.of(Transition.STOPPED);
            }
            return Optional.empty();
        }

        long absoluteTime = server.overworld().getOverworldClockTime();
        long dayTime = absoluteTime % DAY_LENGTH;
        long dayIndex = Math.floorDiv(absoluteTime, DAY_LENGTH);
        boolean active = worldState.bloodMoonActive();
        boolean scheduled = worldState.bloodMoonScheduledForNextNight();

        if (shouldStartScheduled(active, dayTime, dayIndex, worldState.bloodMoonLastRollDay(), scheduled)) {
            worldState.bloodMoonLastRollDay(dayIndex);
            worldState.bloodMoonScheduledForNextNight(false);
            worldState.bloodMoonActive(true);
            return Optional.of(Transition.STARTED);
        }
        if (shouldAttemptStart(active, dayTime, dayIndex, worldState.bloodMoonLastRollDay())) {
            worldState.bloodMoonLastRollDay(dayIndex);
            boolean rolled = shouldStartForMode(
                config.bloodMoon.scheduleMode,
                dayIndex,
                config.bloodMoon.nightTriggerChance,
                config.bloodMoon.nthNight,
                server.overworld().getRandom().nextFloat()
            );
            if (rolled) {
                worldState.bloodMoonActive(true);
                return Optional.of(Transition.STARTED);
            }
        } else if (active && isOutsideNightWindow(dayTime, config.bloodMoon.endTime)) {
            worldState.bloodMoonActive(false);
            return Optional.of(Transition.STOPPED);
        }
        return Optional.empty();
    }

    static boolean isNightStartTick(long dayTime) {
        return dayTime >= NIGHT_START_TIME && dayTime < NIGHT_START_TIME + NIGHT_START_WINDOW_TICKS;
    }

    static boolean shouldAttemptStart(boolean active, long dayTime, long dayIndex, long lastRollDay) {
        return !active && isNightStartTick(dayTime) && lastRollDay != dayIndex;
    }

    static boolean shouldStartScheduled(boolean active, long dayTime, long dayIndex, long lastRollDay, boolean scheduledForNextNight) {
        return !active && scheduledForNextNight && isNightStartTick(dayTime) && lastRollDay != dayIndex;
    }

    static boolean shouldStartForMode(String scheduleMode, long dayIndex, float chance, int nthNight, float randomRoll) {
        float clampedChance = Math.max(0.0f, Math.min(1.0f, chance));
        return switch (normalizeMode(scheduleMode)) {
            case "nth_night" -> dayIndex % Math.max(1, nthNight) == 0L;
            case "full_moon" -> dayIndex % 8L == 0L && randomRoll <= clampedChance;
            default -> randomRoll <= clampedChance;
        };
    }

    static boolean isOutsideNightWindow(long dayTime, long endTime) {
        return dayTime < NIGHT_START_TIME || dayTime > endTime;
    }

    private static String normalizeMode(String mode) {
        if (mode == null) {
            return "chance";
        }
        String normalized = mode.trim().toLowerCase(Locale.ROOT);
        if (normalized.equals("chance") || normalized.equals("nth_night") || normalized.equals("full_moon")) {
            return normalized;
        }
        return "chance";
    }
}

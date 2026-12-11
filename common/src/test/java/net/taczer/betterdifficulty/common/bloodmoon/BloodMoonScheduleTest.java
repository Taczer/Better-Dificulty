package net.taczer.betterdifficulty.common.bloodmoon;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BloodMoonScheduleTest {
    @Test
    void startAttemptWithinNightStartWindow() {
        assertTrue(BloodMoonSchedule.isNightStartTick(12000L));
        assertTrue(BloodMoonSchedule.isNightStartTick(12019L));
        assertFalse(BloodMoonSchedule.isNightStartTick(11999L));
        assertFalse(BloodMoonSchedule.isNightStartTick(12020L));
    }

    @Test
    void shouldAttemptStartOnlyOncePerDay() {
        assertTrue(BloodMoonSchedule.shouldAttemptStart(false, 12000L, 42L, 41L));
        assertTrue(BloodMoonSchedule.shouldAttemptStart(false, 12019L, 42L, 41L));
        assertFalse(BloodMoonSchedule.shouldAttemptStart(false, 12000L, 42L, 42L));
        assertFalse(BloodMoonSchedule.shouldAttemptStart(true, 12000L, 42L, 41L));
        assertFalse(BloodMoonSchedule.shouldAttemptStart(false, 12020L, 42L, 41L));
    }

    @Test
    void scheduledStartTriggersOnlyInNightStartWindowWhenInactive() {
        assertFalse(BloodMoonSchedule.shouldStartScheduled(false, 6000L, 42L, 41L, true));
        assertTrue(BloodMoonSchedule.shouldStartScheduled(false, 12000L, 42L, 41L, true));
        assertTrue(BloodMoonSchedule.shouldStartScheduled(false, 12019L, 42L, 41L, true));
        assertFalse(BloodMoonSchedule.shouldStartScheduled(false, 12020L, 42L, 41L, true));
        assertFalse(BloodMoonSchedule.shouldStartScheduled(true, 12000L, 42L, 41L, true));
        assertFalse(BloodMoonSchedule.shouldStartScheduled(false, 12000L, 42L, 41L, false));
        assertFalse(BloodMoonSchedule.shouldStartScheduled(false, 12000L, 42L, 42L, true));
    }

    @Test
    void nightWindowStopLogicMatchesSchedule() {
        assertFalse(BloodMoonSchedule.isOutsideNightWindow(12000L, 23600L));
        assertFalse(BloodMoonSchedule.isOutsideNightWindow(20000L, 23600L));
        assertFalse(BloodMoonSchedule.isOutsideNightWindow(23600L, 23600L));
        assertTrue(BloodMoonSchedule.isOutsideNightWindow(11999L, 23600L));
        assertTrue(BloodMoonSchedule.isOutsideNightWindow(23601L, 23600L));
    }

    @Test
    void nthNightModeStartsOnlyOnConfiguredNight() {
        assertTrue(BloodMoonSchedule.shouldStartForMode("nth_night", 14L, 0.0f, 7, 0.99f));
        assertFalse(BloodMoonSchedule.shouldStartForMode("nth_night", 15L, 1.0f, 7, 0.0f));
    }

    @Test
    void fullMoonModeRequiresFullMoonDay() {
        assertTrue(BloodMoonSchedule.shouldStartForMode("full_moon", 16L, 1.0f, 7, 0.5f));
        assertFalse(BloodMoonSchedule.shouldStartForMode("full_moon", 17L, 1.0f, 7, 0.0f));
    }

    @Test
    void fullMoonModeStillUsesNightTriggerChanceRoll() {
        assertTrue(BloodMoonSchedule.shouldStartForMode("full_moon", 24L, 0.25f, 7, 0.10f));
        assertFalse(BloodMoonSchedule.shouldStartForMode("full_moon", 24L, 0.25f, 7, 0.50f));
    }
}

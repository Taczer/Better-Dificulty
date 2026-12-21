package net.taczer.betterdifficulty.common.bloodmoon;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Client-side Blood Moon tint driver (Lumien-style smooth night ramp). Updated from the server via sync packet and
 * ticked every client frame for interpolation.
 */
public final class BloodMoonClientState {
    private static boolean networkActive;
    private static float serverTintScale = 1.0f;
    private static long startTime = 12300L;
    private static long endTime = 23600L;
    private static float colorRatio;
    private static float skyRedAdd;
    private static float fogRemove;

    private BloodMoonClientState() {}

    public static void applyFromServer(boolean active, float clientVisualScale, long scheduleStart, long scheduleEnd) {
        BloodMoonClientState.networkActive = active;
        BloodMoonClientState.serverTintScale = Mth.clamp(clientVisualScale, 0.0f, 2.0f);
        BloodMoonClientState.startTime = scheduleStart;
        BloodMoonClientState.endTime = scheduleEnd;
    }

    public static void clientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            resetComputedValues();
            return;
        }
        if (!networkActive || serverTintScale <= 0.0f) {
            resetComputedValues();
            return;
        }
        long relative = minecraft.level.getOverworldClockTime() % 24000L;
        if (relative < startTime || relative > endTime) {
            resetComputedValues();
            return;
        }

        // Lumien-style night pulse: sin from start->end, strongest in mid-night.
        double span = Math.max(1.0d, (double) (endTime - startTime));
        double phase = (relative - startTime) * (Math.PI / span);
        float pulse = Mth.clamp((float) Math.sin(phase), 0.0f, 1.0f);
        colorRatio = pulse * serverTintScale;
        skyRedAdd = colorRatio * 0.10f;
        fogRemove = colorRatio * 0.40f;
    }

    public static float getColorRatio() {
        return colorRatio;
    }

    public static float getSkyRedAdd() {
        return skyRedAdd;
    }

    public static float getFogRemove() {
        return fogRemove;
    }

    /** Equivalent intent to legacy moonColorHook: push moon towards strong red. */
    public static float getMoonTintStrength() {
        return colorRatio;
    }

    public static boolean isVisualActive() {
        return networkActive && serverTintScale > 0.0f;
    }

    private static void resetComputedValues() {
        colorRatio = 0.0f;
        skyRedAdd = 0.0f;
        fogRemove = 0.0f;
    }

    /** Clears visuals when disconnecting (called from client). */
    public static void reset() {
        networkActive = false;
        resetComputedValues();
    }
}

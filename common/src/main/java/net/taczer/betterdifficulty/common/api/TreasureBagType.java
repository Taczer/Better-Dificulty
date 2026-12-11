package net.taczer.betterdifficulty.common.api;

import java.util.Locale;

public enum TreasureBagType {
    ANGLER,
    ELDER_GUARDIAN,
    ENDER_DRAGON,
    PILLAGER,
    WARDEN,
    WITHER,
    /**
     * Boss reward bag for modded or custom bosses (not a vanilla mob). Grant via
     * {@code TreasureBagService.awardBag} / commands; hook your boss death with this type.
     */
    ELDER;

    private static final TreasureBagType[] VALUES = values();

    public String idPath() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static TreasureBagType fromOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= VALUES.length) {
            return ANGLER;
        }
        return VALUES[ordinal];
    }
}

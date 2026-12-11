package net.taczer.betterdifficulty.common.spawn;

public final class SpawnTags {
    /**
     * Added the first time spawn features process a mob. Fabric fires its load event on every chunk load, so without it
     * jockeys, companions and elites would roll again each time. Mobs created by the mod carry it from the start.
     */
    public static final String PROCESSED = "bd_spawn_processed";

    private SpawnTags() {}
}

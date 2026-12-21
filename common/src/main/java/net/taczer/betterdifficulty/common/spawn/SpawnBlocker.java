package net.taczer.betterdifficulty.common.spawn;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.taczer.betterdifficulty.common.BetterDifficultyCommonBootstrap;
import net.taczer.betterdifficulty.common.config.DifficultyFeatureIds;

public final class SpawnBlocker {
    static final int RADIUS = 32;

    private SpawnBlocker() {}

    /**
     * Called from NaturalSpawner (mixin), so it only ever blocks natural spawns, as in Majrusz's Progressive Difficulty.
     * Blocking every monster that joins the world also ate summoned Withers (the skull pattern is cleared first) and
     * villagers converting into witches or zombie villagers (the villager is discarded either way).
     */
    public static boolean blocksNaturalSpawn(ServerLevel level, Mob mob) {
        if (!(mob instanceof Monster) || level.dimension() != Level.OVERWORLD || BetterDifficultyCommonBootstrap.bloodMoonActive()) {
            return false;
        }
        if (!BetterDifficultyCommonBootstrap.config().difficultyFeatures.isEnabled(DifficultyFeatureIds.SPAWN_BLOCKER)) {
            return false;
        }
        return mob.blockPosition().distSqr(level.getRespawnData().pos()) <= RADIUS * RADIUS;
    }
}

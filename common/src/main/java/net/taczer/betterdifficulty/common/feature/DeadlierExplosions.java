package net.taczer.betterdifficulty.common.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.taczer.betterdifficulty.common.BetterDifficultyCommonBootstrap;
import net.taczer.betterdifficulty.common.config.DifficultyFeatureIds;

/**
 * As in Majrusz's Progressive Difficulty: explosions grow by up to 26% of their radius and catch fire with up to 75%
 * chance, both scaled by the clamped regional difficulty at the blast (which the game stage raises). Bigger radius means
 * more blocks and more damage. The earlier version added a flat hit next to the explosion, which the invulnerability
 * window after the blast swallowed.
 */
public final class DeadlierExplosions {
    static final float RADIUS_MULTIPLIER = 1.2599f;
    static final float FIRE_CHANCE = 0.75f;

    public record Result(float radius, boolean fire) {}

    private DeadlierExplosions() {}

    /** Called from Explosion#explode (mixin); null means "leave the explosion as it is". */
    public static Result apply(Level level, double x, double y, double z, float radius, boolean fire) {
        if (level.isClientSide() || !BetterDifficultyCommonBootstrap.config().difficultyFeatures.isEnabled(DifficultyFeatureIds.DEADLIER_EXPLOSIONS)) {
            return null;
        }
        float crd = level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)).getSpecialMultiplier();
        if (crd <= 0.0f) {
            return null;
        }
        return new Result(scaledRadius(radius, crd), fire || level.random.nextFloat() < FIRE_CHANCE * crd);
    }

    static float scaledRadius(float radius, float crd) {
        return radius + radius * crd * (RADIUS_MULTIPLIER - 1.0f);
    }
}

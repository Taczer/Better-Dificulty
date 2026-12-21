package net.taczer.betterdifficulty.common.feature;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.taczer.betterdifficulty.common.BetterDifficultyCommonBootstrap;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.config.DifficultyFeatureIds;

/**
 * As in Majrusz's Progressive Difficulty: from the Master stage, an enderman that hits a target in melee may teleport
 * it up to 6 blocks away. The chance is 50% scaled by the clamped regional difficulty at the target.
 */
public final class EndermanTeleport {
    static final float CHANCE = 0.5f;
    static final double OFFSET = 6.0;
    private static final int ATTEMPTS = 8;

    private EndermanTeleport() {}

    /** Call after a living entity took damage. */
    public static void afterDamage(LivingEntity victim, DamageSource source) {
        if (!(victim.level() instanceof ServerLevel level) || !victim.isAlive()) {
            return;
        }
        if (!(source.getEntity() instanceof EnderMan) || !source.isDirect()) {
            return;
        }
        if (!BetterDifficultyCommonBootstrap.config().difficultyFeatures.isEnabled(DifficultyFeatureIds.ENDERMAN_TELEPORT_ATTACK)
            || !BetterDifficultyCommonBootstrap.globalStage().atLeast(GameStage.MASTER)) {
            return;
        }
        float crd = level.getCurrentDifficultyAt(victim.blockPosition()).getSpecialMultiplier();
        if (level.getRandom().nextFloat() >= CHANCE * crd) {
            return;
        }
        teleportNearby(level, victim);
    }

    static boolean teleportNearby(ServerLevel level, LivingEntity victim) {
        double fromX = victim.getX();
        double fromY = victim.getY();
        double fromZ = victim.getZ();
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            double x = fromX + (level.getRandom().nextDouble() * 2.0 - 1.0) * OFFSET;
            double z = fromZ + (level.getRandom().nextDouble() * 2.0 - 1.0) * OFFSET;
            double y = fromY + level.getRandom().nextInt(4);
            // randomTeleport walks down to the ground and rejects spots inside blocks or liquid, like chorus fruit.
            if (victim.randomTeleport(x, y, z, true)) {
                level.playSound(null, fromX, fromY, fromZ, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0f, 1.0f);
                victim.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0f, 1.0f);
                return true;
            }
        }
        return false;
    }
}

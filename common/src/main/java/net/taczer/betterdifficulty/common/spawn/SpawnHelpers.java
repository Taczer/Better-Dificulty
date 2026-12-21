package net.taczer.betterdifficulty.common.spawn;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;

public final class SpawnHelpers {
    private static final int FREE_SPOT_ATTEMPTS = 8;
    private static final double COMPANION_SPREAD = 1.5;

    private SpawnHelpers() {}

    /** A random spot within {@code spread} blocks (same height) where a mob of {@code type} fits, or null. */
    public static Vec3 findFreeSpot(ServerLevel level, EntityType<?> type, Vec3 origin, double spread) {
        for (int attempt = 0; attempt < FREE_SPOT_ATTEMPTS; attempt++) {
            double x = origin.x + (level.getRandom().nextDouble() * 2.0 - 1.0) * spread;
            double z = origin.z + (level.getRandom().nextDouble() * 2.0 - 1.0) * spread;
            if (level.noCollision(type.getSpawnAABB(x, origin.y, z))) {
                return new Vec3(x, origin.y, z);
            }
        }
        return null;
    }

    /**
     * An extra monster of the same type next to {@code original} (spawn rate increaser, mob groups). It gets normal
     * equipment from finalizeSpawn (a skeleton gets its bow) and is skipped when there is no free space, so it never
     * appears inside a cave wall.
     */
    public static void spawnCompanion(Monster original, String tag) {
        if (!(original.level() instanceof ServerLevel level)) {
            return;
        }
        Entity created = original.getType().create(level, EntitySpawnReason.EVENT);
        if (!(created instanceof Monster companion)) {
            return;
        }
        Vec3 spot = findFreeSpot(level, companion.getType(), original.position(), COMPANION_SPREAD);
        if (spot == null) {
            return;
        }
        companion.snapTo(spot.x, spot.y, spot.z, level.getRandom().nextFloat() * 360.0f, 0.0f);
        companion.addTag(tag);
        companion.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(spot)), EntitySpawnReason.EVENT, null);
        level.addFreshEntityWithPassengers(companion);
    }
}

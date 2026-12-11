package net.taczer.betterdifficulty.common.spawn;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.taczer.betterdifficulty.common.api.GameStage;

/**
 * Spider jockeys as in Majrusz's Progressive Difficulty: 12.5% of new spiders from the Expert stage get a skeleton rider.
 * The spider is an ordinary hostile mob, so it despawns together with its rider like a vanilla jockey.
 */
public final class JockeySpawn {
    static final float CHANCE = 0.125f;

    private JockeySpawn() {}

    public static void tryApply(ServerLevel level, Monster monster, GameStage stage) {
        // isVehicle: vanilla already gave this spider a skeleton (1% in Spider.finalizeSpawn).
        if (monster.getType() != EntityType.SPIDER || monster.isVehicle() || !stage.atLeast(GameStage.EXPERT)
                || level.random.nextFloat() >= CHANCE) {
            return;
        }

        Skeleton skeleton = EntityType.SKELETON.create(level);
        if (skeleton == null) {
            return;
        }

        skeleton.moveTo(monster.getX(), monster.getY(), monster.getZ(), monster.getYRot(), 0.0f);
        skeleton.finalizeSpawn(level, level.getCurrentDifficultyAt(monster.blockPosition()), MobSpawnType.JOCKEY, null);
        skeleton.startRiding(monster, true);
        level.addFreshEntity(skeleton);
    }

    /**
     * Up to 1.1.1 zombies and skeletons were put on chickens without the jockey flag, so neither the chicken nor the
     * rider ever despawned and they piled up in caves. A chicken carrying a monster is a jockey in vanilla too,
     * so the flag is restored when such a pair is loaded.
     */
    public static void fixLegacyChickenJockey(Entity entity) {
        if (entity instanceof Chicken chicken && chicken.getFirstPassenger() instanceof Monster) {
            chicken.setChickenJockey(true);
        }
        if (entity instanceof Monster && entity.getVehicle() instanceof Chicken chicken) {
            chicken.setChickenJockey(true);
        }
    }
}

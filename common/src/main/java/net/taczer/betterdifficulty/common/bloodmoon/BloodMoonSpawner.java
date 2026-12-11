package net.taczer.betterdifficulty.common.bloodmoon;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;
import net.taczer.betterdifficulty.common.config.DifficultyConfig;

public final class BloodMoonSpawner {
    public static final int SPAWN_INTERVAL_TICKS = 20;
    public static final int ATTEMPTS_PER_PLAYER = 5;
    public static final int SPAWN_RADIUS_CHUNKS = 4;
    public static final int MIN_DISTANCE_SQ = 24 * 24;
    public static final int MAX_DISTANCE_SQ = 64 * 64;
    public static final String BLOOD_MOON_SPAWN_TAG = "bd_bloodmoon_spawned";

    private BloodMoonSpawner() {}

    public static void tick(ServerLevel level, DifficultyConfig.BloodMoon config, Consumer<String> warningSink) {
        if (level == null || config == null) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL || level.dimension() != Level.OVERWORLD) {
            return;
        }

        Consumer<String> sink = warningSink == null ? message -> {} : warningSink;
        Set<ResourceLocation> whitelist = toResourceLocationSet(config.spawnWhitelist);
        Set<ResourceLocation> blacklist = whitelist.isEmpty() ? toResourceLocationSet(config.spawnBlacklist) : Set.of();
        RandomSource random = level.random;
        // Without a cap the spawner added up to 5 monsters per player every second for the whole night.
        int cap = config.extraMonsterCap(MobCategory.MONSTER.getMaxInstancesPerChunk());
        if (cap <= 0) {
            return;
        }

        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            int nearby = level.getEntitiesOfClass(Entity.class, player.getBoundingBox().inflate(Math.sqrt(MAX_DISTANCE_SQ)),
                entity -> entity.getTags().contains(BLOOD_MOON_SPAWN_TAG)).size();
            for (int attempt = 0; attempt < ATTEMPTS_PER_PLAYER && nearby < cap; attempt++) {
                try {
                    if (trySpawnNearPlayer(level, player, config, whitelist, blacklist, random, sink)) {
                        nearby++;
                    }
                } catch (RuntimeException exception) {
                    sink.accept("Blood Moon spawner failed for one spawn attempt: " + exception.getMessage());
                }
            }
        }
    }

    private static boolean trySpawnNearPlayer(
        ServerLevel level,
        ServerPlayer player,
        DifficultyConfig.BloodMoon config,
        Set<ResourceLocation> whitelist,
        Set<ResourceLocation> blacklist,
        RandomSource random,
        Consumer<String> warningSink
    ) {
        int chunkX = player.chunkPosition().x + random.nextInt(SPAWN_RADIUS_CHUNKS * 2 + 1) - SPAWN_RADIUS_CHUNKS;
        int chunkZ = player.chunkPosition().z + random.nextInt(SPAWN_RADIUS_CHUNKS * 2 + 1) - SPAWN_RADIUS_CHUNKS;
        int x = (chunkX << 4) + random.nextInt(16);
        int z = (chunkZ << 4) + random.nextInt(16);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos spawnPos = new BlockPos(x, y, z);
        boolean canSeeSky = level.canSeeSkyFromBelowWater(spawnPos);

        double distanceSq = player.blockPosition().distSqr(spawnPos);
        if (!isEligiblePosition(distanceSq, config.surfaceSpawnOnly, canSeeSky)) {
            return false;
        }

        Holder<Biome> biome = level.getBiome(spawnPos);
        WeightedRandomList<MobSpawnSettings.SpawnerData> candidates = biome.value().getMobSettings().getMobs(MobCategory.MONSTER);
        Optional<MobSpawnSettings.SpawnerData> selected = selectSpawner(candidates, whitelist, blacklist, random);
        if (selected.isEmpty()) {
            return false;
        }

        EntityType<?> entityType = selected.get().type;
        if (!SpawnPlacements.checkSpawnRules(entityType, level, MobSpawnType.NATURAL, spawnPos, random)) {
            return false;
        }

        Entity entity = entityType.create(level);
        if (entity == null) {
            return false;
        }

        entity.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, random.nextFloat() * 360.0f, 0.0f);
        if (entity instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.NATURAL, null);
        }
        entity.addTag(BLOOD_MOON_SPAWN_TAG);
        if (entity instanceof LivingEntity livingEntity) {
            BloodMoonSpecialSpawns.tryApply(level, livingEntity, config, true, warningSink);
        }
        return level.addFreshEntity(entity);
    }

    static boolean isEligiblePosition(double distanceSq, boolean surfaceSpawnOnly, boolean canSeeSky) {
        if (distanceSq < MIN_DISTANCE_SQ || distanceSq > MAX_DISTANCE_SQ) {
            return false;
        }
        return !surfaceSpawnOnly || canSeeSky;
    }

    private static Optional<MobSpawnSettings.SpawnerData> selectSpawner(
        WeightedRandomList<MobSpawnSettings.SpawnerData> candidates,
        Set<ResourceLocation> whitelist,
        Set<ResourceLocation> blacklist,
        RandomSource random
    ) {
        List<MobSpawnSettings.SpawnerData> filtered = candidates.unwrap().stream()
            .filter(candidate -> isAllowedEntityType(BuiltInRegistries.ENTITY_TYPE.getKey(candidate.type), whitelist, blacklist))
            .toList();
        if (filtered.isEmpty()) {
            return Optional.empty();
        }
        return WeightedRandomList.create(filtered).getRandom(random);
    }

    static boolean isAllowedEntityType(ResourceLocation entityType, List<String> whitelist, List<String> blacklist) {
        return isAllowedEntityType(entityType, toResourceLocationSet(whitelist), toResourceLocationSet(blacklist));
    }

    static boolean isAllowedEntityType(ResourceLocation entityType, Set<ResourceLocation> whitelist, Set<ResourceLocation> blacklist) {
        if (entityType == null) {
            return false;
        }
        if (!whitelist.isEmpty()) {
            return whitelist.contains(entityType);
        }
        return !blacklist.contains(entityType);
    }

    static Set<ResourceLocation> toResourceLocationSet(List<String> values) {
        Set<ResourceLocation> parsed = new HashSet<>();
        if (values == null) {
            return parsed;
        }
        for (String value : values) {
            if (value == null || value.isBlank()) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(value.trim());
            if (id != null) {
                parsed.add(id);
            }
        }
        return parsed;
    }
}

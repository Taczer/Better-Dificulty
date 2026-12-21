package net.taczer.betterdifficulty.fabric;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.illager.Evoker;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonAnnounce;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonSchedule;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonSleep;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonSpawner;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonSpecialSpawns;
import net.taczer.betterdifficulty.common.config.DifficultyFeatureIds;
import net.taczer.betterdifficulty.common.spawn.CursedArmor;
import net.taczer.betterdifficulty.common.spawn.EliteMobs;
import net.taczer.betterdifficulty.common.feature.EndermanTeleport;
import net.taczer.betterdifficulty.common.spawn.JockeySpawn;
import net.taczer.betterdifficulty.common.spawn.PlayerZombie;
import net.taczer.betterdifficulty.common.spawn.SpawnHelpers;
import net.taczer.betterdifficulty.common.spawn.SpawnTags;

public final class FabricGameplayEvents {
    private static final long HEAVY_SCAN_INTERVAL_TICKS = 5L;
    private static final long RAID_REWARD_RETENTION_TICKS = 20L * 60L * 5L;
    private static final long LIGHTNING_SOUND_COOLDOWN_TICKS = 20L * 10L; // 10s between audible mod-triggered thunder
    private static final float MOD_LIGHTNING_MAX_SOUND_DISTANCE_BLOCKS = 200.0f;
    private static final float MOD_LIGHTNING_SOUND_VOLUME = MOD_LIGHTNING_MAX_SOUND_DISTANCE_BLOCKS / 16.0f;
    private static final Identifier SPAWN_HEALTH_BOOST = BetterDifficultyFabricEntrypoint.id("spawn_health_boost");
    private static final Identifier SPAWN_DAMAGE_BOOST = BetterDifficultyFabricEntrypoint.id("spawn_damage_boost");
    private static final Identifier SPAWN_SPEED_BOOST = BetterDifficultyFabricEntrypoint.id("spawn_speed_boost");
    private static final String TAG_GROUP_SPAWNED = "bd_group_spawned";
    private static final String TAG_RATE_SPAWNED = "bd_rate_spawned";
    private static final String TAG_SPAWN_PROCESSED = SpawnTags.PROCESSED;
    /** Added by MixinServerLevel in addFreshEntity and removed on load: marks entities that are new, not loaded. */
    public static final String TAG_FRESH = "bd_fresh";
    private static final Map<EntityType<?>, TreasureBagType> BOSS_REWARDS = Map.of(
        EntityType.ELDER_GUARDIAN, TreasureBagType.ELDER_GUARDIAN,
        EntityType.ENDER_DRAGON, TreasureBagType.ENDER_DRAGON,
        EntityType.WARDEN, TreasureBagType.WARDEN,
        EntityType.WITHER, TreasureBagType.WITHER
    );
    private static long lastAudibleLightningTick = Long.MIN_VALUE;

    public static void register() {
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
            if (!joined) {
                return;
            }

            FabricDifficultyRuntime.TREASURE_SERVICE.getProgress(player.getUUID());
            FabricDifficultyRuntime.LAST_FISH_CAUGHT.put(
                player.getUUID(),
                player.getStats().getValue(Stats.CUSTOM, Stats.FISH_CAUGHT)
            );
            FabricNetworking.syncAllTreasureProgress(player);
            FabricNetworking.syncBloodMoonState(player);
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> FabricNetworking.syncBloodMoonState(handler.player));

        EntitySleepEvents.ALLOW_SLEEPING.register(FabricGameplayEvents::onAllowSleeping);

        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {
            if (destination.dimension() == Level.NETHER || destination.dimension() == Level.END) {
                FabricDifficultyRuntime.STAGE_SERVICE.increaseGlobalStage(GameStage.EXPERT);
            }
        });

        ServerLivingEntityEvents.AFTER_DEATH.register(FabricGameplayEvents::onAfterDeath);
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register(FabricGameplayEvents::onAfterKilledOtherEntity);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(FabricGameplayEvents::onAllowDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(FabricGameplayEvents::onAfterDamage);
        ServerEntityEvents.ENTITY_LOAD.register(FabricGameplayEvents::onEntityLoad);
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (isFeatureEnabled(DifficultyFeatureIds.CURSED_ARMOR) && world instanceof ServerLevel level) {
                CursedArmor.onChestUse(level, hitResult.getBlockPos(), player, FabricDifficultyRuntime.STAGE_SERVICE.getGlobalStage());
            }
            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(FabricGameplayEvents::onServerTick);
    }

    private static void onAfterDeath(net.minecraft.world.entity.LivingEntity entity, DamageSource source) {
        boolean bloodMoonNoLoot = !FabricDifficultyRuntime.CONFIG.bloodMoon.mobsDropLoot
            && entity.entityTags().contains(BloodMoonSpawner.BLOOD_MOON_SPAWN_TAG);

        if (isFeatureEnabled(DifficultyFeatureIds.CREEPER_CHAIN_REACTION) && entity instanceof Creeper creeper && source.is(DamageTypeTags.IS_EXPLOSION)) {
            igniteNearbyCreepers(creeper, 6.0);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.DROWNED_LIGHTNING_BOLT) && entity instanceof Drowned drowned && drowned.level() instanceof ServerLevel level) {
            spawnLightning(level, BlockPos.containing(drowned.position()));
        }

        if (isFeatureEnabled(DifficultyFeatureIds.SPAWN_PLAYER_ZOMBIE) && entity instanceof ServerPlayer deadPlayer) {
            PlayerZombie.spawn(deadPlayer);
        }

        EliteMobs.onDeath(entity);

        if (!(source.getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        if (bloodMoonNoLoot) {
            return;
        }
        EliteMobs.rewardKill(attacker.level(), entity, attacker);

        EntityType<?> entityType = entity.getType();
        TreasureBagType rewardBag = BOSS_REWARDS.get(entityType);
        if (rewardBag != null) {
            FabricDifficultyRuntime.TREASURE_SERVICE.awardBag(attacker.getUUID(), rewardBag, 1);
            ItemStack rewardStack = new ItemStack(BetterDifficultyFabricEntrypoint.TREASURE_BAGS.get(rewardBag));
            if (!attacker.addItem(rewardStack)) {
                attacker.drop(rewardStack, false);
            }
        }

        if (entityType == EntityType.ENDER_DRAGON) {
            FabricDifficultyRuntime.STAGE_SERVICE.increaseGlobalStage(GameStage.MASTER);
        }
    }

    private static void onAfterKilledOtherEntity(ServerLevel world, Entity attacker, net.minecraft.world.entity.LivingEntity killedEntity, DamageSource damageSource) {
        if (!(attacker instanceof ServerPlayer killer)) {
            return;
        }

        if (isFeatureEnabled(DifficultyFeatureIds.EXPERIENCE_BONUS)) {
            GameStage stage = FabricDifficultyRuntime.STAGE_SERVICE.getGlobalStage();
            float multiplier = switch (stage) {
                case NORMAL -> 0.0f;
                case EXPERT -> 0.25f;
                case MASTER -> 0.50f;
            };
            if (multiplier > 0.0f) {
                int baseXp = killedEntity.getExperienceReward(world, killer);
                int bonus = Math.max(1, (int) (baseXp * multiplier));
                killer.giveExperiencePoints(bonus);
            }
        }

        if (isFeatureEnabled(DifficultyFeatureIds.DOUBLE_LOOT)) {
            GameStage stage = FabricDifficultyRuntime.STAGE_SERVICE.getGlobalStage();
            if (stage != GameStage.NORMAL && world.getRandom().nextFloat() <= (stage == GameStage.MASTER ? 0.55f : 0.30f)) {
                LootTable lootTable = killedEntity.getLootTable().map(key -> world.getServer().reloadableRegistries().getLootTable(key)).orElse(LootTable.EMPTY);
                LootParams params = new LootParams.Builder(world)
                    .withParameter(LootContextParams.THIS_ENTITY, killedEntity)
                    .withParameter(LootContextParams.ORIGIN, killedEntity.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, world.damageSources().playerAttack(killer))
                    .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, killer)
                    .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, killer)
                    .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer)
                    .create(LootContextParamSets.ENTITY);

                for (ItemStack extra : lootTable.getRandomItems(params, killedEntity.getLootTableSeed())) {
                    killedEntity.spawnAtLocation(world, extra);
                }
            }
        }
    }

    private static boolean onAllowDamage(net.minecraft.world.entity.LivingEntity entity, DamageSource source, float amount) {
        if (isFeatureEnabled(DifficultyFeatureIds.CREEPER_EXPLOSION_IMMUNITY) && entity instanceof Creeper && source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        return true;
    }

    private static void onAfterDamage(net.minecraft.world.entity.LivingEntity entity, DamageSource source, float baseDamageTaken, float damageTaken, boolean blocked) {
        EliteMobs.afterDamage(entity, source, damageTaken);
        EndermanTeleport.afterDamage(entity, source);

        if (isFeatureEnabled(DifficultyFeatureIds.MOBS_APPLY_EFFECTS) && entity instanceof Player player && source.getEntity() instanceof Monster && player.level() instanceof ServerLevel level) {
            if (player.isCreative() || player.isSpectator()) {
                return;
            }
            if (level.getRandom().nextFloat() <= 0.20f) {
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
            }
            if (level.getRandom().nextFloat() <= 0.15f) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 0));
            }
        }
    }

    private static void onEntityLoad(Entity entity, ServerLevel level) {
        // ENTITY_LOAD also fires for entities loaded with their chunk. Only those that went through addFreshEntity
        // (tagged by MixinServerLevel) are new, as NeoForge's loadedFromDisk() tells it; the rest get the legacy fix.
        if (!entity.removeTag(TAG_FRESH)) {
            JockeySpawn.fixLegacyChickenJockey(entity);
            return;
        }

        retargetPillagerFireworkRocket(entity);
        if (!(entity instanceof Mob mob) || !mob.addTag(TAG_SPAWN_PROCESSED)) {
            return;
        }

        if (isFeatureEnabled(DifficultyFeatureIds.SPAWN_KILLER_BUNNY) && entity instanceof Rabbit rabbit && level.getRandom().nextFloat() <= 0.03f) {
            rabbit.setComponent(DataComponents.RABBIT_VARIANT, Rabbit.Variant.EVIL);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.BLOCK_ILLUSIONER_FROM_JOINING_RAIDS) && entity.getType() == EntityType.ILLUSIONER && entity instanceof Raider raider && raider.hasActiveRaid()) {
            entity.discard();
            return;
        }

        if (!(entity instanceof Monster monster)) {
            return;
        }

        GameStage stage = FabricDifficultyRuntime.STAGE_SERVICE.getGlobalStage();
        if (isFeatureEnabled(DifficultyFeatureIds.MOBS_SPAWN_STRONGER)) {
            applyStageAttributes(monster, stage);
        }

        if (monster instanceof Creeper creeper) {
            if (isFeatureEnabled(DifficultyFeatureIds.CREEPER_SPAWN_CHARGED) && level.getRandom().nextFloat() <= (stage == GameStage.MASTER ? 0.25f : 0.10f)) {
                spawnLightning(level, creeper.blockPosition());
            }
            if (isFeatureEnabled(DifficultyFeatureIds.CREEPER_SPAWN_DEBUFFED) && level.getRandom().nextFloat() <= 0.15f) {
                creeper.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20 * 45, 0));
                creeper.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 45, 0));
            }
        }

        if (isFeatureEnabled(DifficultyFeatureIds.EVOKER_WITH_TOTEM) && monster instanceof Evoker evoker) {
            evoker.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        }

        if (isFeatureEnabled(DifficultyFeatureIds.PILLAGER_WITH_FIREWORKS) && monster instanceof Pillager pillager) {
            pillager.setItemSlot(EquipmentSlot.OFFHAND, createCombatFireworks(16));
        }

        if (isFeatureEnabled(DifficultyFeatureIds.JOCKEY_SPAWN)) {
            JockeySpawn.tryApply(level, monster, stage);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.ELITE_MOBS)) {
            EliteMobs.tryApply(level, monster, stage);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.SPAWN_RATE_INCREASER) && !monster.entityTags().contains(TAG_RATE_SPAWNED)
            && level.getRandom().nextFloat() < FabricDifficultyRuntime.CONFIG.difficultyFeatures.companionChance(stage)) {
            SpawnHelpers.spawnCompanion(monster, TAG_RATE_SPAWNED);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.MOB_GROUPS) && !monster.entityTags().contains(TAG_GROUP_SPAWNED) && level.getRandom().nextFloat() <= 0.15f) {
            SpawnHelpers.spawnCompanion(monster, TAG_GROUP_SPAWNED);
            if (stage == GameStage.MASTER) {
                SpawnHelpers.spawnCompanion(monster, TAG_GROUP_SPAWNED);
            }
        }

        BloodMoonSpecialSpawns.tryApply(
            level,
            monster,
            FabricDifficultyRuntime.CONFIG.bloodMoon,
            FabricDifficultyRuntime.WORLD_STATE.bloodMoonActive(),
            message -> BetterDifficultyFabricEntrypoint.LOGGER.warn("[BloodMoon] {}", message)
        );
    }

    private static void onServerTick(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        long gameTime = overworld.getGameTime();
        handleBloodMoon(server);
        if (FabricDifficultyRuntime.WORLD_STATE.bloodMoonActive() && gameTime % BloodMoonSpawner.SPAWN_INTERVAL_TICKS == 0L) {
            BloodMoonSpawner.tick(
                overworld,
                FabricDifficultyRuntime.CONFIG.bloodMoon,
                message -> BetterDifficultyFabricEntrypoint.LOGGER.debug("[BloodMoon] {}", message)
            );
        }
        handleFishingProgress(server);
        handleRaidRewards(server);
        EliteMobs.tick(server);
        if (gameTime % HEAVY_SCAN_INTERVAL_TICKS == 0L) {
            handleCreepersBehindWalls(overworld);
        }
    }

    private static void handleBloodMoon(MinecraftServer server) {
        BloodMoonSchedule.tick(server, FabricDifficultyRuntime.CONFIG, FabricDifficultyRuntime.WORLD_STATE).ifPresent(transition -> {
            FabricDifficultyRuntime.PLATFORM_HOOKS.markWorldStateDirty();
            net.minecraft.network.chat.Component message = transition == BloodMoonSchedule.Transition.STARTED
                ? BloodMoonAnnounce.started()
                : BloodMoonAnnounce.ended();
            server.getPlayerList().broadcastSystemMessage(message, false);
            FabricNetworking.broadcastBloodMoonState(server);
        });
    }

    private static Player.BedSleepingProblem onAllowSleeping(Player player, BlockPos sleepingPos) {
        if (player instanceof ServerPlayer serverPlayer
            && FabricDifficultyRuntime.CONFIG.bloodMoon.enabled
            && BloodMoonSleep.shouldBlockSleep(serverPlayer, FabricDifficultyRuntime.CONFIG, FabricDifficultyRuntime.WORLD_STATE)) {
            player.sendSystemMessage(BloodMoonAnnounce.noSleep());
            return Player.BedSleepingProblem.NOT_SAFE;
        }
        return null;
    }

    private static void handleFishingProgress(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID playerId = player.getUUID();
            int currentCaught = player.getStats().getValue(Stats.CUSTOM, Stats.FISH_CAUGHT);
            int previousCaught = FabricDifficultyRuntime.LAST_FISH_CAUGHT.getOrDefault(playerId, currentCaught);

            if (currentCaught <= previousCaught) {
                FabricDifficultyRuntime.LAST_FISH_CAUGHT.put(playerId, currentCaught);
                continue;
            }

            int delta = currentCaught - previousCaught;
            int requirement = FabricDifficultyRuntime.CONFIG.treasureBags.fishingRequirement;
            int left = FabricDifficultyRuntime.FISHING_COUNTER.getOrDefault(playerId, requirement);
            left -= delta;

            while (left <= 0) {
                left += requirement;
                ItemStack rewardStack = new ItemStack(BetterDifficultyFabricEntrypoint.TREASURE_BAGS.get(TreasureBagType.ANGLER));
                if (!player.addItem(rewardStack)) {
                    player.drop(rewardStack, false);
                }
            }

            FabricDifficultyRuntime.FISHING_COUNTER.put(playerId, left);
            FabricDifficultyRuntime.LAST_FISH_CAUGHT.put(playerId, currentCaught);
            FabricDifficultyRuntime.PLATFORM_HOOKS.markWorldStateDirty();
        }
    }

    private static void handleRaidRewards(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        Set<Integer> activeRaidIds = new HashSet<>();
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            Raid raid = player.level().getRaidAt(player.blockPosition());
            if (raid == null) {
                continue;
            }

            OptionalInt maybeRaidId = player.level().getRaids().getId(raid);
            if (maybeRaidId.isEmpty()) {
                continue;
            }
            int raidId = maybeRaidId.getAsInt();
            activeRaidIds.add(raidId);
            if (FabricDifficultyRuntime.REWARDED_RAIDS.containsKey(raidId)) {
                // Keep rewarded raid entries alive while raid stays active; cleanup removes stale inactive IDs later.
                FabricDifficultyRuntime.REWARDED_RAIDS.put(raidId, now);
                continue;
            }
            if (!raid.isVictory()) {
                continue;
            }

            FabricDifficultyRuntime.REWARDED_RAIDS.put(raidId, now);
            for (ServerPlayer candidate : player.level().players()) {
                Raid candidateRaid = candidate.level().getRaidAt(candidate.blockPosition());
                if (candidateRaid == raid) {
                    ItemStack rewardStack = new ItemStack(BetterDifficultyFabricEntrypoint.TREASURE_BAGS.get(TreasureBagType.PILLAGER));
                    if (!candidate.addItem(rewardStack)) {
                        candidate.drop(rewardStack, false);
                    }
                }
            }
        }

        FabricDifficultyRuntime.REWARDED_RAIDS.entrySet().removeIf(entry ->
            !activeRaidIds.contains(entry.getKey()) && (now - entry.getValue()) > RAID_REWARD_RETENTION_TICKS
        );
    }

    private static void handleCreepersBehindWalls(ServerLevel level) {
        if (!isFeatureEnabled(DifficultyFeatureIds.CREEPER_EXPLODE_BEHIND_WALL)) {
            return;
        }

        for (ServerPlayer player : level.players()) {
            AABB box = player.getBoundingBox().inflate(8.0);
            for (Creeper creeper : level.getEntitiesOfClass(Creeper.class, box)) {
                if (creeper.getTarget() != player || creeper.hasLineOfSight(player)) {
                    continue;
                }
                if (creeper.distanceToSqr(player) <= 8.0) {
                    creeper.ignite();
                    creeper.setSwellDir(1);
                }
            }
        }
    }

    private static void applyStageAttributes(Monster monster, GameStage stage) {
        double healthBonus = stage == GameStage.MASTER ? 0.25 : stage == GameStage.EXPERT ? 0.12 : 0.0;
        double damageBonus = stage == GameStage.MASTER ? 0.20 : stage == GameStage.EXPERT ? 0.08 : 0.0;
        double speedBonus = stage == GameStage.MASTER ? 0.10 : stage == GameStage.EXPERT ? 0.05 : 0.0;

        if (healthBonus > 0.0) {
            var maxHealth = monster.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null && !maxHealth.hasModifier(SPAWN_HEALTH_BOOST)) {
                maxHealth.addPermanentModifier(new AttributeModifier(SPAWN_HEALTH_BOOST, maxHealth.getBaseValue() * healthBonus, AttributeModifier.Operation.ADD_VALUE));
                monster.setHealth(monster.getMaxHealth());
            }
        }

        if (damageBonus > 0.0) {
            var attack = monster.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null && !attack.hasModifier(SPAWN_DAMAGE_BOOST)) {
                attack.addPermanentModifier(new AttributeModifier(SPAWN_DAMAGE_BOOST, damageBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }

        if (speedBonus > 0.0) {
            var speed = monster.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && !speed.hasModifier(SPAWN_SPEED_BOOST)) {
                speed.addPermanentModifier(new AttributeModifier(SPAWN_SPEED_BOOST, speedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
    }

    private static void igniteNearbyCreepers(Creeper origin, double radius) {
        if (!(origin.level() instanceof ServerLevel level)) {
            return;
        }

        for (Creeper nearby : level.getEntitiesOfClass(Creeper.class, origin.getBoundingBox().inflate(radius))) {
            if (nearby == origin) {
                continue;
            }
            nearby.ignite();
            nearby.setSwellDir(1);
        }
    }

    private static void spawnLightning(ServerLevel level, BlockPos pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) {
            return;
        }
        bolt.setSilent(true);
        long now = level.getGameTime();
        if (now - lastAudibleLightningTick >= LIGHTNING_SOUND_COOLDOWN_TICKS) {
            lastAudibleLightningTick = now;
            level.playSound(
                null,
                pos.getX() + 0.5,
                pos.getY(),
                pos.getZ() + 0.5,
                SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.WEATHER,
                MOD_LIGHTNING_SOUND_VOLUME,
                0.9f + level.getRandom().nextFloat() * 0.2f
            );
        }
        bolt.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        level.addFreshEntity(bolt);
    }

    private static boolean isFeatureEnabled(String featureId) {
        return FabricDifficultyRuntime.CONFIG.difficultyFeatures.isEnabled(featureId);
    }

    private static ItemStack createCombatFireworks(int count) {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET, count);
        stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(FireworkExplosion.DEFAULT)));
        return stack;
    }

    private static void retargetPillagerFireworkRocket(Entity entity) {
        if (!isFeatureEnabled(DifficultyFeatureIds.PILLAGER_WITH_FIREWORKS) || !(entity instanceof FireworkRocketEntity rocket)) {
            return;
        }
        if (!(rocket.getOwner() instanceof Pillager pillager)) {
            return;
        }
        if (!(pillager.getTarget() instanceof Player target) || !target.isAlive()) {
            return;
        }

        Vec3 direction = target.getEyePosition().subtract(rocket.position());
        if (direction.lengthSqr() < 1.0e-6) {
            return;
        }

        double speed = Math.max(0.9, rocket.getDeltaMovement().length());
        rocket.setDeltaMovement(direction.normalize().scale(speed));
        rocket.needsSync = true;
    }

    private FabricGameplayEvents() {}
}

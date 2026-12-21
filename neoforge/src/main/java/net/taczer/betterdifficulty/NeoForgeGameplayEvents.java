package net.taczer.betterdifficulty;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.illager.Evoker;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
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

public final class NeoForgeGameplayEvents {
    private static final long HEAVY_SCAN_INTERVAL_TICKS = 5L;
    private static final long RAID_REWARD_RETENTION_TICKS = 20L * 60L * 5L;
    private static final long LIGHTNING_SOUND_COOLDOWN_TICKS = 20L * 10L; // 10s between audible mod-triggered thunder
    private static final float MOD_LIGHTNING_MAX_SOUND_DISTANCE_BLOCKS = 200.0f;
    private static final float MOD_LIGHTNING_SOUND_VOLUME = MOD_LIGHTNING_MAX_SOUND_DISTANCE_BLOCKS / 16.0f;
    private static final Identifier SPAWN_HEALTH_BOOST = Identifier.fromNamespaceAndPath(BetterDifficultyMod.MOD_ID, "spawn_health_boost");
    private static final Identifier SPAWN_DAMAGE_BOOST = Identifier.fromNamespaceAndPath(BetterDifficultyMod.MOD_ID, "spawn_damage_boost");
    private static final Identifier SPAWN_SPEED_BOOST = Identifier.fromNamespaceAndPath(BetterDifficultyMod.MOD_ID, "spawn_speed_boost");
    private static final String TAG_GROUP_SPAWNED = "bd_group_spawned";
    private static final String TAG_RATE_SPAWNED = "bd_rate_spawned";
    private static final String TAG_SPAWN_PROCESSED = SpawnTags.PROCESSED;
    private long lastAudibleLightningTick = Long.MIN_VALUE;
    private static final Map<EntityType<?>, TreasureBagType> BOSS_REWARDS = Map.of(
        EntityType.ELDER_GUARDIAN, TreasureBagType.ELDER_GUARDIAN,
        EntityType.ENDER_DRAGON, TreasureBagType.ENDER_DRAGON,
        EntityType.WARDEN, TreasureBagType.WARDEN,
        EntityType.WITHER, TreasureBagType.WITHER
    );

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BetterDifficultyRuntime.TREASURE_SERVICE.getProgress(player.getUUID());
        BetterDifficultyNetworking.syncAllTreasureProgress(player);
        BetterDifficultyNetworking.syncBloodMoonState(player);
    }

    @SubscribeEvent
    public void onCanPlayerSleep(CanPlayerSleepEvent event) {
        if (event.getVanillaProblem() != null) {
            return;
        }
        if (BloodMoonSleep.shouldBlockSleep(event.getEntity(), BetterDifficultyRuntime.CONFIG, BetterDifficultyRuntime.WORLD_STATE)) {
            event.setProblem(Player.BedSleepingProblem.NOT_SAFE);
            event.getEntity().sendSystemMessage(BloodMoonAnnounce.noSleep());
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() == Level.NETHER || event.getTo() == Level.END) {
            BetterDifficultyRuntime.STAGE_SERVICE.increaseGlobalStage(GameStage.EXPERT);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (isFeatureEnabled(DifficultyFeatureIds.CREEPER_CHAIN_REACTION) && event.getEntity() instanceof Creeper creeper && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            igniteNearbyCreepers(creeper, 6.0);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.DROWNED_LIGHTNING_BOLT) && event.getEntity() instanceof Drowned drowned && drowned.level() instanceof ServerLevel level) {
            spawnLightning(level, BlockPos.containing(drowned.position()));
        }

        if (isFeatureEnabled(DifficultyFeatureIds.SPAWN_PLAYER_ZOMBIE) && event.getEntity() instanceof ServerPlayer deadPlayer) {
            PlayerZombie.spawn(deadPlayer);
        }

        EliteMobs.onDeath(event.getEntity());

        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) {
            return;
        }

        boolean bloodMoonNoLoot = !BetterDifficultyRuntime.CONFIG.bloodMoon.mobsDropLoot
            && event.getEntity().entityTags().contains(BloodMoonSpawner.BLOOD_MOON_SPAWN_TAG);
        if (!bloodMoonNoLoot) {
            EliteMobs.rewardKill(attacker.level(), event.getEntity(), attacker);
        }

        EntityType<?> entityType = event.getEntity().getType();
        TreasureBagType rewardBag = BOSS_REWARDS.get(entityType);
        if (rewardBag != null) {
            BetterDifficultyRuntime.TREASURE_SERVICE.awardBag(attacker.getUUID(), rewardBag, 1);
            ItemStack rewardStack = new ItemStack(BetterDifficultyMod.TREASURE_BAGS.get(rewardBag).get());
            if (!attacker.addItem(rewardStack)) {
                attacker.drop(rewardStack, false);
            }
        }

        if (entityType == EntityType.ENDER_DRAGON) {
            BetterDifficultyRuntime.STAGE_SERVICE.increaseGlobalStage(GameStage.MASTER);
        }
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (!BetterDifficultyRuntime.CONFIG.bloodMoon.mobsDropLoot
            && event.getEntity().entityTags().contains(BloodMoonSpawner.BLOOD_MOON_SPAWN_TAG)) {
            event.getDrops().clear();
            return;
        }

        if (!isFeatureEnabled(DifficultyFeatureIds.DOUBLE_LOOT) || event.getDrops().isEmpty() || !(event.getEntity().level() instanceof ServerLevel serverLevel)) {
            return;
        }

        GameStage stage = BetterDifficultyRuntime.STAGE_SERVICE.getGlobalStage();
        if (stage == GameStage.NORMAL) {
            return;
        }

        List<ItemEntity> extraDrops = new ArrayList<>();
        for (ItemEntity original : event.getDrops()) {
            if (serverLevel.getRandom().nextFloat() <= (stage == GameStage.MASTER ? 0.55f : 0.30f)) {
                extraDrops.add(new ItemEntity(serverLevel, original.getX(), original.getY(), original.getZ(), original.getItem().copy()));
            }
        }
        event.getDrops().addAll(extraDrops);
    }

    @SubscribeEvent
    public void onExperienceDrop(LivingExperienceDropEvent event) {
        if (!isFeatureEnabled(DifficultyFeatureIds.EXPERIENCE_BONUS)) {
            return;
        }

        GameStage stage = BetterDifficultyRuntime.STAGE_SERVICE.getGlobalStage();
        int bonus = switch (stage) {
            case NORMAL -> 0;
            case EXPERT -> (int) (event.getDroppedExperience() * 0.25f);
            case MASTER -> (int) (event.getDroppedExperience() * 0.50f);
        };
        event.setDroppedExperience(event.getDroppedExperience() + bonus);
    }

    @SubscribeEvent
    public void onItemFished(ItemFishedEvent event) {
        Player player = event.getEntity();
        UUID playerId = player.getUUID();
        int left = BetterDifficultyRuntime.FISHING_COUNTER.getOrDefault(playerId, BetterDifficultyRuntime.CONFIG.treasureBags.fishingRequirement);
        left -= 1;
        if (left <= 0) {
            left = BetterDifficultyRuntime.CONFIG.treasureBags.fishingRequirement;
            ItemStack rewardStack = new ItemStack(BetterDifficultyMod.TREASURE_BAGS.get(TreasureBagType.ANGLER).get());
            if (!player.addItem(rewardStack)) {
                player.drop(rewardStack, false);
            }
        }
        BetterDifficultyRuntime.FISHING_COUNTER.put(playerId, left);
        BetterDifficultyRuntime.PLATFORM_HOOKS.markWorldStateDirty();
    }

    @SubscribeEvent
    public void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (isFeatureEnabled(DifficultyFeatureIds.CREEPER_EXPLOSION_IMMUNITY) && event.getEntity() instanceof Creeper && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            event.setCanceled(true);
            return;
        }

        if (!isFeatureEnabled(DifficultyFeatureIds.MOBS_APPLY_EFFECTS)) {
            return;
        }

        if (event.getEntity() instanceof Player player && event.getSource().getEntity() instanceof Monster) {
            if (!(player.level() instanceof ServerLevel level)) {
                return;
            }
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

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        EliteMobs.afterDamage(event.getEntity(), event.getSource(), event.getHealthDamage());
        EndermanTeleport.afterDamage(event.getEntity(), event.getSource());
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isFeatureEnabled(DifficultyFeatureIds.CURSED_ARMOR) && event.getLevel() instanceof ServerLevel level) {
            CursedArmor.onChestUse(level, event.getPos(), event.getEntity(), BetterDifficultyRuntime.STAGE_SERVICE.getGlobalStage());
        }
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }

        Entity entity = event.getEntity();
        if (event.loadedFromDisk()) {
            JockeySpawn.fixLegacyChickenJockey(entity);
            return;
        }

        retargetPillagerFireworkRocket(entity);
        if (!(entity instanceof Mob mob) || !mob.addTag(TAG_SPAWN_PROCESSED)) {
            return;
        }
        if (isFeatureEnabled(DifficultyFeatureIds.SPAWN_KILLER_BUNNY) && entity instanceof Rabbit rabbit && event.getLevel().getRandom().nextFloat() <= 0.03f) {
            rabbit.setComponent(DataComponents.RABBIT_VARIANT, Rabbit.Variant.EVIL);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.BLOCK_ILLUSIONER_FROM_JOINING_RAIDS) && entity.getType() == EntityType.ILLUSIONER && entity instanceof Raider raider && raider.hasActiveRaid()) {
            event.setCanceled(true);
            return;
        }

        if (!(entity instanceof Monster monster)) {
            return;
        }

        GameStage stage = BetterDifficultyRuntime.STAGE_SERVICE.getGlobalStage();
        if (isFeatureEnabled(DifficultyFeatureIds.MOBS_SPAWN_STRONGER)) {
            applyStageAttributes(monster, stage);
        }

        if (monster instanceof Creeper creeper) {
            if (isFeatureEnabled(DifficultyFeatureIds.CREEPER_SPAWN_CHARGED) && event.getLevel().getRandom().nextFloat() <= (stage == GameStage.MASTER ? 0.25f : 0.10f)) {
                spawnLightning((ServerLevel) event.getLevel(), creeper.blockPosition());
            }
            if (isFeatureEnabled(DifficultyFeatureIds.CREEPER_SPAWN_DEBUFFED) && event.getLevel().getRandom().nextFloat() <= 0.15f) {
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
            JockeySpawn.tryApply((ServerLevel) event.getLevel(), monster, stage);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.ELITE_MOBS)) {
            EliteMobs.tryApply((ServerLevel) event.getLevel(), monster, stage);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.SPAWN_RATE_INCREASER) && !monster.entityTags().contains(TAG_RATE_SPAWNED)
            && event.getLevel().getRandom().nextFloat() < BetterDifficultyRuntime.CONFIG.difficultyFeatures.companionChance(stage)) {
            SpawnHelpers.spawnCompanion(monster, TAG_RATE_SPAWNED);
        }

        if (isFeatureEnabled(DifficultyFeatureIds.MOB_GROUPS) && !monster.entityTags().contains(TAG_GROUP_SPAWNED) && event.getLevel().getRandom().nextFloat() <= 0.15f) {
            SpawnHelpers.spawnCompanion(monster, TAG_GROUP_SPAWNED);
            if (stage == GameStage.MASTER) {
                SpawnHelpers.spawnCompanion(monster, TAG_GROUP_SPAWNED);
            }
        }

        BloodMoonSpecialSpawns.tryApply(
            (ServerLevel) event.getLevel(),
            monster,
            BetterDifficultyRuntime.CONFIG.bloodMoon,
            BetterDifficultyRuntime.WORLD_STATE.bloodMoonActive(),
            message -> BetterDifficultyMod.LOGGER.warn("[BloodMoon] {}", message)
        );
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long gameTime = overworld.getGameTime();
        handleBloodMoon(event);
        if (BetterDifficultyRuntime.WORLD_STATE.bloodMoonActive() && gameTime % BloodMoonSpawner.SPAWN_INTERVAL_TICKS == 0L) {
            BloodMoonSpawner.tick(
                overworld,
                BetterDifficultyRuntime.CONFIG.bloodMoon,
                message -> BetterDifficultyMod.LOGGER.debug("[BloodMoon] {}", message)
            );
        }
        handleRaidRewards(event);
        EliteMobs.tick(event.getServer());
        if (gameTime % HEAVY_SCAN_INTERVAL_TICKS == 0L) {
            handleCreepersBehindWalls(overworld);
        }
    }

    private void handleBloodMoon(ServerTickEvent.Post event) {
        BloodMoonSchedule.tick(event.getServer(), BetterDifficultyRuntime.CONFIG, BetterDifficultyRuntime.WORLD_STATE).ifPresent(transition -> {
            BetterDifficultyRuntime.PLATFORM_HOOKS.markWorldStateDirty();
            net.minecraft.network.chat.Component message = transition == BloodMoonSchedule.Transition.STARTED
                ? BloodMoonAnnounce.started()
                : BloodMoonAnnounce.ended();
            event.getServer().getPlayerList().broadcastSystemMessage(message, false);
            BetterDifficultyNetworking.broadcastBloodMoonState(event.getServer());
        });
    }

    private void handleRaidRewards(ServerTickEvent.Post event) {
        long now = event.getServer().overworld().getGameTime();
        Set<Integer> activeRaidIds = new HashSet<>();
        List<ServerPlayer> players = event.getServer().getPlayerList().getPlayers();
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
            if (BetterDifficultyRuntime.REWARDED_RAIDS.containsKey(raidId)) {
                // Keep rewarded raid entries alive while raid stays active; cleanup removes stale inactive IDs later.
                BetterDifficultyRuntime.REWARDED_RAIDS.put(raidId, now);
                continue;
            }
            if (!raid.isVictory()) {
                continue;
            }

            BetterDifficultyRuntime.REWARDED_RAIDS.put(raidId, now);
            for (ServerPlayer candidate : player.level().players()) {
                Raid candidateRaid = candidate.level().getRaidAt(candidate.blockPosition());
                if (candidateRaid == raid) {
                    ItemStack rewardStack = new ItemStack(BetterDifficultyMod.TREASURE_BAGS.get(TreasureBagType.PILLAGER).get());
                    if (!candidate.addItem(rewardStack)) {
                        candidate.drop(rewardStack, false);
                    }
                }
            }
        }

        BetterDifficultyRuntime.REWARDED_RAIDS.entrySet().removeIf(entry ->
            !activeRaidIds.contains(entry.getKey()) && (now - entry.getValue()) > RAID_REWARD_RETENTION_TICKS
        );
    }

    private void handleCreepersBehindWalls(ServerLevel level) {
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

    private void applyStageAttributes(Monster monster, GameStage stage) {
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

    private void igniteNearbyCreepers(Creeper origin, double radius) {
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


    private void spawnLightning(ServerLevel level, BlockPos pos) {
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

    private boolean isFeatureEnabled(String featureId) {
        return BetterDifficultyRuntime.CONFIG.difficultyFeatures.isEnabled(featureId);
    }

    private static ItemStack createCombatFireworks(int count) {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET, count);
        stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(FireworkExplosion.DEFAULT)));
        return stack;
    }

    private void retargetPillagerFireworkRocket(Entity entity) {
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
}

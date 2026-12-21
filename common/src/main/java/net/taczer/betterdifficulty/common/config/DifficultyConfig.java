package net.taczer.betterdifficulty.common.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.taczer.betterdifficulty.common.api.GameStage;

public final class DifficultyConfig {
    public final GameStages gameStages = new GameStages();
    public final DifficultyFeatures difficultyFeatures = new DifficultyFeatures();
    public final BloodMoon bloodMoon = new BloodMoon();
    public final TreasureBags treasureBags = new TreasureBags();

    public void resetToDefaults() {
        copyFrom(new DifficultyConfig());
    }

    public void copyFrom(DifficultyConfig other) {
        if (other == null) {
            return;
        }

        gameStages.crdPenaltyExpert = other.gameStages.crdPenaltyExpert;
        gameStages.crdPenaltyMaster = other.gameStages.crdPenaltyMaster;

        difficultyFeatures.spawnRateIncreaserEnabled = other.difficultyFeatures.spawnRateIncreaserEnabled;
        difficultyFeatures.spawnRateExpertMultiplier = other.difficultyFeatures.spawnRateExpertMultiplier;
        difficultyFeatures.spawnRateMasterMultiplier = other.difficultyFeatures.spawnRateMasterMultiplier;
        difficultyFeatures.featureToggles.clear();
        difficultyFeatures.featureToggles.putAll(other.difficultyFeatures.featureToggles);

        bloodMoon.enabled = other.bloodMoon.enabled;
        bloodMoon.startTime = other.bloodMoon.startTime;
        bloodMoon.endTime = other.bloodMoon.endTime;
        bloodMoon.nightTriggerChance = other.bloodMoon.nightTriggerChance;
        bloodMoon.scheduleMode = other.bloodMoon.scheduleMode;
        bloodMoon.nthNight = other.bloodMoon.nthNight;
        bloodMoon.spawnRateMultiplier = other.bloodMoon.spawnRateMultiplier;
        bloodMoon.surfaceSpawnOnly = other.bloodMoon.surfaceSpawnOnly;
        bloodMoon.spawnWhitelist.clear();
        bloodMoon.spawnWhitelist.addAll(other.bloodMoon.spawnWhitelist);
        bloodMoon.spawnBlacklist.clear();
        bloodMoon.spawnBlacklist.addAll(other.bloodMoon.spawnBlacklist);
        bloodMoon.mobsDropLoot = other.bloodMoon.mobsDropLoot;
        bloodMoon.preventSleep = other.bloodMoon.preventSleep;
        bloodMoon.clientVisualIntensity = other.bloodMoon.clientVisualIntensity;
        bloodMoon.crdPenalty = other.bloodMoon.crdPenalty;
        bloodMoon.specialSpawns.clear();
        for (SpecialSpawn source : other.bloodMoon.specialSpawns) {
            SpecialSpawn target = new SpecialSpawn();
            target.entityType = source.entityType;
            target.chance = source.chance;
            target.nbtTag = source.nbtTag;
            bloodMoon.specialSpawns.add(target);
        }

        treasureBags.fishingRequirement = other.treasureBags.fishingRequirement;
        treasureBags.showProgressTooltip = other.treasureBags.showProgressTooltip;
    }

    /**
     * Added to the clamped regional difficulty (0..1) by the game stage and, while it lasts, the Blood Moon, as in
     * Majrusz's Progressive Difficulty.
     */
    public float crdPenalty(GameStage stage, boolean bloodMoonActive) {
        float penalty = switch (stage) {
            case NORMAL -> 0.0f;
            case EXPERT -> gameStages.crdPenaltyExpert;
            case MASTER -> gameStages.crdPenaltyMaster;
        };
        return bloodMoonActive ? penalty + bloodMoon.crdPenalty : penalty;
    }

    public static final class GameStages {
        public float crdPenaltyExpert = 0.15f;
        public float crdPenaltyMaster = 0.30f;
    }

    public static final class DifficultyFeatures {
        public boolean spawnRateIncreaserEnabled = true;
        public float spawnRateExpertMultiplier = 1.10f;
        public float spawnRateMasterMultiplier = 1.20f;
        public final Map<String, Boolean> featureToggles = new HashMap<>();

        public DifficultyFeatures() {
            this.featureToggles.put(DifficultyFeatureIds.BLOCK_ILLUSIONER_FROM_JOINING_RAIDS, true);
            this.featureToggles.put(DifficultyFeatureIds.CREEPER_CHAIN_REACTION, true);
            this.featureToggles.put(DifficultyFeatureIds.CREEPER_EXPLODE_BEHIND_WALL, true);
            this.featureToggles.put(DifficultyFeatureIds.CREEPER_EXPLOSION_IMMUNITY, true);
            this.featureToggles.put(DifficultyFeatureIds.CREEPER_SPAWN_CHARGED, true);
            this.featureToggles.put(DifficultyFeatureIds.CREEPER_SPAWN_DEBUFFED, true);
            this.featureToggles.put(DifficultyFeatureIds.CURSED_ARMOR, true);
            this.featureToggles.put(DifficultyFeatureIds.DEADLIER_EXPLOSIONS, true);
            this.featureToggles.put(DifficultyFeatureIds.DOUBLE_LOOT, true);
            this.featureToggles.put(DifficultyFeatureIds.DROWNED_LIGHTNING_BOLT, true);
            this.featureToggles.put(DifficultyFeatureIds.ELITE_MOBS, true);
            this.featureToggles.put(DifficultyFeatureIds.ENDERMAN_TELEPORT_ATTACK, true);
            this.featureToggles.put(DifficultyFeatureIds.EVOKER_WITH_TOTEM, true);
            this.featureToggles.put(DifficultyFeatureIds.EXPERIENCE_BONUS, true);
            this.featureToggles.put(DifficultyFeatureIds.JOCKEY_SPAWN, true);
            this.featureToggles.put(DifficultyFeatureIds.MOB_GROUPS, true);
            this.featureToggles.put(DifficultyFeatureIds.MOBS_APPLY_EFFECTS, true);
            this.featureToggles.put(DifficultyFeatureIds.MOBS_SPAWN_STRONGER, true);
            this.featureToggles.put(DifficultyFeatureIds.PILLAGER_WITH_FIREWORKS, true);
            this.featureToggles.put(DifficultyFeatureIds.SPAWN_BLOCKER, true);
            this.featureToggles.put(DifficultyFeatureIds.SPAWN_KILLER_BUNNY, true);
            this.featureToggles.put(DifficultyFeatureIds.SPAWN_PLAYER_ZOMBIE, true);
            this.featureToggles.put(DifficultyFeatureIds.SPAWN_RATE_INCREASER, true);
        }

        public boolean isEnabled(String featureId) {
            return this.featureToggles.getOrDefault(featureId, true);
        }

        /**
         * Chance that a new monster brings one more of its kind: a spawn rate multiplier of 1.10 means about 10% more
         * monsters. The Normal stage stays at vanilla rates, as in Majrusz's Progressive Difficulty.
         */
        public float companionChance(GameStage stage) {
            if (!spawnRateIncreaserEnabled) {
                return 0.0f;
            }
            float multiplier = switch (stage) {
                case NORMAL -> 1.0f;
                case EXPERT -> spawnRateExpertMultiplier;
                case MASTER -> spawnRateMasterMultiplier;
            };
            return Math.max(0.0f, Math.min(1.0f, multiplier - 1.0f));
        }
    }

    public static final class BloodMoon {
        private static final String DEFAULT_ZOMBIE_SPECIAL_SPAWN_SNBT =
            "{equipment:{feet:{id:\"minecraft:diamond_boots\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:protection\":3}}},legs:{id:\"minecraft:diamond_leggings\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:protection\":3}}},chest:{id:\"minecraft:diamond_chestplate\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:protection\":3}}},head:{id:\"minecraft:diamond_helmet\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:protection\":3}}}},drop_chances:{feet:0.25f,legs:0.25f,chest:0.25f,head:0.25f}}";
        private static final String DEFAULT_SKELETON_SPECIAL_SPAWN_SNBT =
            "{equipment:{mainhand:{id:\"minecraft:bow\",count:1,components:{\"minecraft:enchantments\":{\"minecraft:power\":5}}}},drop_chances:{mainhand:0.35f}}";
        // Defaults written by the 1.21.1 builds. Since 1.21.5 mobs save "equipment" and "drop_chances" instead of
        // ArmorItems/HandItems, so these would silently do nothing in a config carried over to 26.1.
        private static final String LEGACY_ZOMBIE_SPECIAL_SPAWN_SNBT =
            "{ArmorItems:[{id:\"minecraft:diamond_boots\",count:1,components:{\"minecraft:enchantments\":{levels:{\"minecraft:protection\":3}}}},{id:\"minecraft:diamond_leggings\",count:1,components:{\"minecraft:enchantments\":{levels:{\"minecraft:protection\":3}}}},{id:\"minecraft:diamond_chestplate\",count:1,components:{\"minecraft:enchantments\":{levels:{\"minecraft:protection\":3}}}},{id:\"minecraft:diamond_helmet\",count:1,components:{\"minecraft:enchantments\":{levels:{\"minecraft:protection\":3}}}}],ArmorDropChances:[0.25f,0.25f,0.25f,0.25f]}";
        private static final String LEGACY_SKELETON_SPECIAL_SPAWN_SNBT =
            "{HandItems:[{id:\"minecraft:bow\",count:1,components:{\"minecraft:enchantments\":{levels:{\"minecraft:power\":5}}}}],HandDropChances:[0.35f]}";

        public boolean enabled = true;
        public long startTime = 12000L;
        public long endTime = 23600L;
        public float nightTriggerChance = 0.0666f;
        public String scheduleMode = "chance";
        public int nthNight = 7;
        /**
         * Blood Moon monsters on top of vanilla ones: up to {@code (multiplier - 1)} times the vanilla monster cap around
         * each player. {@code 1} = no extra spawns, {@code 2} = up to one more vanilla cap (70).
         */
        public float spawnRateMultiplier = 2.0f;
        /**
         * Lumien-style: boost {@link #spawnRateMultiplier}, {@link #specialSpawns}, and enforcement hooks only when the
         * mob spawns on the overworld surface (open sky above), not in caves.
         */
        public boolean surfaceSpawnOnly = false;
        public final List<String> spawnWhitelist = new ArrayList<>();
        public final List<String> spawnBlacklist = new ArrayList<>();
        public boolean mobsDropLoot = false;
        /** Block sleeping in beds while the Blood Moon state is active (overworld night window). */
        public boolean preventSleep = true;
        /**
         * Red fog / sky / lightmap tint on clients. Strength {@code 0..1}, multiplied by local night smoothstep.
         * Set {@code 0} to disable visuals without turning off mechanics.
         */
        public float clientVisualIntensity = 1.0f;
        /** Added to the clamped regional difficulty while the Blood Moon lasts (Majrusz-style CRD). */
        public float crdPenalty = 0.5f;
        /**
         * While Blood Moon is active, each natural spawn that matches {@code entityType} gets an
         * independent {@code chance} roll (0..1). On success, {@code nbtTag} merges into the entity
         * (SNBT compound, same form as {@code /data merge entity}).
         */
        public final List<SpecialSpawn> specialSpawns = new ArrayList<>();

        /** How many Blood Moon monsters may be around one player at once; 0 turns the extra spawner off. */
        public int extraMonsterCap(int vanillaMonsterCap) {
            return Math.max(0, Math.round(vanillaMonsterCap * (spawnRateMultiplier - 1.0f)));
        }

        public BloodMoon() {
            SpecialSpawn z = new SpecialSpawn();
            z.entityType = "minecraft:zombie";
            z.chance = 0.12f;
            z.nbtTag = DEFAULT_ZOMBIE_SPECIAL_SPAWN_SNBT;
            this.specialSpawns.add(z);

            SpecialSpawn s = new SpecialSpawn();
            s.entityType = "minecraft:skeleton";
            s.chance = 0.10f;
            s.nbtTag = DEFAULT_SKELETON_SPECIAL_SPAWN_SNBT;
            this.specialSpawns.add(s);
        }
    }

    /** Replaces an unchanged 1.21.1 default nbt_tag with its 26.1 form; any other value is returned as is. */
    public static String upgradeLegacyNbtTag(String nbtTag) {
        if (BloodMoon.LEGACY_ZOMBIE_SPECIAL_SPAWN_SNBT.equals(nbtTag)) {
            return BloodMoon.DEFAULT_ZOMBIE_SPECIAL_SPAWN_SNBT;
        }
        if (BloodMoon.LEGACY_SKELETON_SPECIAL_SPAWN_SNBT.equals(nbtTag)) {
            return BloodMoon.DEFAULT_SKELETON_SPECIAL_SPAWN_SNBT;
        }
        return nbtTag;
    }

    public static final class SpecialSpawn {
        public String entityType = "";
        /** Probability in {@code 0..1} per matching spawn during Blood Moon. */
        public float chance;
        public String nbtTag = "";
    }

    public static final class TreasureBags {
        public int fishingRequirement = 16;
        public boolean showProgressTooltip = true;
    }
}

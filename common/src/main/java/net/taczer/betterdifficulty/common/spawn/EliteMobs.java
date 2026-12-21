package net.taczer.betterdifficulty.common.spawn;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.taczer.betterdifficulty.common.api.GameStage;

/**
 * Elite monsters from the Expert stage: a few percent of new monsters get one or two traits, more health, a name that
 * lists the traits, trait particles and an extra loot roll plus experience when a player kills them. Otherwise they are
 * ordinary mobs and despawn like any monster (a custom name alone does not make a mob persistent; only a name tag does).
 */
public final class EliteMobs {
    public static final String TAG = "bd_elite";
    static final String SUMMONED_TAG = "bd_elite_summoned";
    static final float EXPERT_CHANCE = 0.04f;
    static final float MASTER_CHANCE = 0.08f;
    static final float MASTER_SECOND_TRAIT_CHANCE = 0.5f;
    static final double HEALTH_BONUS = 0.5;
    static final float VAMPIRIC_HEAL_RATIO = 0.5f;
    static final int SUMMONED_HELPERS = 2;
    static final int EXPLOSION_DELAY_TICKS = 30;
    static final float EXPLOSION_POWER = 2.5f;
    static final int EXTRA_XP_MULTIPLIER = 2;
    private static final int PARTICLE_INTERVAL_TICKS = 10;
    private static final double PARTICLE_RANGE = 24.0;
    private static final Set<EntityType<?>> EXCLUDED = Set.of(
        EntityType.WITHER, EntityType.WARDEN, EntityType.ELDER_GUARDIAN, EntityType.GIANT,
        EntityType.VEX, EntityType.ENDERMITE, EntityType.SILVERFISH
    );
    private static final List<PendingExplosion> PENDING_EXPLOSIONS = new ArrayList<>();

    public enum Trait {
        ARMORED("armored", ParticleTypes.CRIT),
        SWIFT("swift", ParticleTypes.CLOUD),
        VAMPIRIC("vampiric", ParticleTypes.DAMAGE_INDICATOR),
        EXPLOSIVE("explosive", ParticleTypes.SMOKE),
        SUMMONER("summoner", ParticleTypes.WITCH);

        private final String id;
        private final SimpleParticleType particle;

        Trait(String id, SimpleParticleType particle) {
            this.id = id;
            this.particle = particle;
        }

        public String tag() {
            return TAG + "_" + this.id;
        }

        public boolean isOn(Entity entity) {
            return entity.entityTags().contains(this.tag());
        }

        String translationKey() {
            return "betterdifficulty.elite.trait." + this.id;
        }
    }

    /** Bound to its server: in single player a later world runs in the same JVM and must not inherit pending blasts. */
    private record PendingExplosion(MinecraftServer server, ResourceKey<Level> dimension, Vec3 position, int dueTick) {}

    private EliteMobs() {}

    public static boolean isElite(Entity entity) {
        return entity.entityTags().contains(TAG);
    }

    public static void tryApply(ServerLevel level, Monster monster, GameStage stage) {
        if (!stage.atLeast(GameStage.EXPERT) || EXCLUDED.contains(monster.getType()) || monster.hasCustomName()) {
            return;
        }
        float chance = stage == GameStage.MASTER ? MASTER_CHANCE : EXPERT_CHANCE;
        if (level.getRandom().nextFloat() >= chance) {
            return;
        }

        List<Trait> pool = new ArrayList<>(List.of(Trait.values()));
        if (monster instanceof Creeper) {
            pool.remove(Trait.EXPLOSIVE);
        }
        int count = stage == GameStage.MASTER && level.getRandom().nextFloat() < MASTER_SECOND_TRAIT_CHANCE ? 2 : 1;
        List<Trait> traits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            traits.add(pool.remove(level.getRandom().nextInt(pool.size())));
        }
        makeElite(monster, traits);
    }

    static void makeElite(Mob mob, List<Trait> traits) {
        mob.addTag(TAG);
        traits.forEach(trait -> mob.addTag(trait.tag()));

        addModifier(mob, Attributes.MAX_HEALTH, "elite_health", HEALTH_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (traits.contains(Trait.ARMORED)) {
            addModifier(mob, Attributes.ARMOR, "elite_armor", 6.0, AttributeModifier.Operation.ADD_VALUE);
            addModifier(mob, Attributes.ARMOR_TOUGHNESS, "elite_armor_toughness", 2.0, AttributeModifier.Operation.ADD_VALUE);
            addModifier(mob, Attributes.KNOCKBACK_RESISTANCE, "elite_knockback_resistance", 0.5, AttributeModifier.Operation.ADD_VALUE);
        }
        if (traits.contains(Trait.SWIFT)) {
            addModifier(mob, Attributes.MOVEMENT_SPEED, "elite_speed", 0.3, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        mob.setHealth(mob.getMaxHealth());

        MutableComponent traitNames = Component.empty();
        for (int i = 0; i < traits.size(); i++) {
            if (i > 0) {
                traitNames.append(" ");
            }
            traitNames.append(Component.translatable(traits.get(i).translationKey()));
        }
        mob.setCustomName(Component.translatable("betterdifficulty.elite.name", traitNames, mob.getType().getDescription())
            .withStyle(ChatFormatting.GOLD));
    }

    /** Call after a living entity took damage: vampiric attackers heal, summoners call helpers the first time they are hit. */
    public static void afterDamage(LivingEntity victim, DamageSource source, float damage) {
        if (damage <= 0.0f || !(victim.level() instanceof ServerLevel level)) {
            return;
        }

        if (source.getEntity() instanceof Mob attacker && attacker != victim && attacker.isAlive() && Trait.VAMPIRIC.isOn(attacker)) {
            attacker.heal(damage * VAMPIRIC_HEAL_RATIO);
        }

        if (victim instanceof Mob elite && elite.isAlive() && Trait.SUMMONER.isOn(elite)
            && source.getEntity() instanceof LivingEntity attacker && attacker != victim && elite.addTag(SUMMONED_TAG)) {
            summonHelpers(level, elite, attacker);
        }
    }

    private static void summonHelpers(ServerLevel level, Mob elite, LivingEntity attacker) {
        for (int i = 0; i < SUMMONED_HELPERS; i++) {
            Entity created = elite.getType().create(level, EntitySpawnReason.REINFORCEMENT);
            if (!(created instanceof Mob helper)) {
                continue;
            }
            Vec3 free = SpawnHelpers.findFreeSpot(level, helper.getType(), elite.position(), 2.0);
            Vec3 spot = free != null ? free : elite.position();
            helper.snapTo(spot.x, spot.y, spot.z, level.getRandom().nextFloat() * 360.0f, 0.0f);
            // Helpers are plain mobs: no elites, jockeys or companions from them.
            helper.addTag(SpawnTags.PROCESSED);
            helper.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(spot)), EntitySpawnReason.REINFORCEMENT, null);
            helper.setTarget(attacker);
            level.addFreshEntityWithPassengers(helper);
        }
        level.sendParticles(ParticleTypes.WITCH, elite.getX(), elite.getY() + elite.getBbHeight() * 0.5, elite.getZ(), 20, 0.6, 0.6, 0.6, 0.1);
        level.playSound(null, elite.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.0f, 1.0f);
    }

    /** Call when a living entity dies: explosive elites blow up after a short, audible fuse. */
    public static void onDeath(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !Trait.EXPLOSIVE.isOn(entity)) {
            return;
        }
        level.playSound(null, entity.blockPosition(), SoundEvents.CREEPER_PRIMED, SoundSource.HOSTILE, 1.0f, 0.5f);
        MinecraftServer server = level.getServer();
        PENDING_EXPLOSIONS.add(new PendingExplosion(server, level.dimension(), entity.position(), server.getTickCount() + EXPLOSION_DELAY_TICKS));
    }

    /** Call when a player killed an entity (and loot is allowed): elites drop one more loot roll and extra experience. */
    public static void rewardKill(ServerLevel level, LivingEntity killed, ServerPlayer killer) {
        if (!isElite(killed)) {
            return;
        }
        LootTable lootTable = killed.getLootTable().map(key -> level.getServer().reloadableRegistries().getLootTable(key)).orElse(LootTable.EMPTY);
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.THIS_ENTITY, killed)
            .withParameter(LootContextParams.ORIGIN, killed.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(killer))
            .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, killer)
            .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, killer)
            .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer)
            .create(LootContextParamSets.ENTITY);
        for (ItemStack extra : lootTable.getRandomItems(params, killed.getLootTableSeed())) {
            killed.spawnAtLocation(level, extra);
        }
        int experience = killed.getExperienceReward(level, killer) * EXTRA_XP_MULTIPLIER;
        if (experience > 0) {
            ExperienceOrb.award(level, killed.position(), experience);
        }
    }

    /** Call every server tick: runs due explosions and shows trait particles around elites near players. */
    public static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (!PENDING_EXPLOSIONS.isEmpty()) {
            // Collect first: an explosion can kill another explosive elite, which schedules a new entry.
            List<PendingExplosion> due = new ArrayList<>();
            PENDING_EXPLOSIONS.removeIf(explosion -> explosion.server() != server);
            PENDING_EXPLOSIONS.removeIf(explosion -> explosion.dueTick() <= now && due.add(explosion));
            for (PendingExplosion explosion : due) {
                ServerLevel level = server.getLevel(explosion.dimension());
                if (level != null) {
                    Vec3 pos = explosion.position();
                    level.explode(null, pos.x, pos.y, pos.z, EXPLOSION_POWER, Level.ExplosionInteraction.MOB);
                }
            }
        }

        if (now % PARTICLE_INTERVAL_TICKS != 0) {
            return;
        }
        Set<Mob> shown = new HashSet<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerLevel level = player.level();
            for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(PARTICLE_RANGE), EliteMobs::isElite)) {
                if (!shown.add(mob)) {
                    continue;
                }
                for (Trait trait : Trait.values()) {
                    if (trait.isOn(mob)) {
                        level.sendParticles(trait.particle, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 2,
                            mob.getBbWidth() * 0.4, mob.getBbHeight() * 0.3, mob.getBbWidth() * 0.4, 0.0);
                    }
                }
            }
        }
    }

    private static void addModifier(Mob mob, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = mob.getAttribute(attribute);
        Identifier id = Identifier.fromNamespaceAndPath("betterdifficulty", name);
        if (instance != null && !instance.hasModifier(id)) {
            instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }
}

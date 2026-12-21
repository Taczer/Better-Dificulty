package net.taczer.betterdifficulty.common.bloodmoon;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.taczer.betterdifficulty.common.config.DifficultyConfig;

public final class BloodMoonSpecialSpawns {
    private static final String TAG_APPLIED = "bd_bloodmoon_special";
    private static final Map<String, ParsedTag> PARSED_TAG_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> WARNED_INVALID_TAGS = ConcurrentHashMap.newKeySet();

    private BloodMoonSpecialSpawns() {}

    public static void tryApply(
        ServerLevel level,
        LivingEntity entity,
        DifficultyConfig.BloodMoon bloodMoon,
        boolean bloodMoonActive,
        Consumer<String> warningSink
    ) {
        if (!bloodMoon.enabled || !bloodMoonActive) {
            return;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (bloodMoon.surfaceSpawnOnly && !isSurfaceSpawn(level, entity.blockPosition())) {
            return;
        }
        List<DifficultyConfig.SpecialSpawn> rules = bloodMoon.specialSpawns;
        if (rules == null || rules.isEmpty() || entity.entityTags().contains(TAG_APPLIED)) {
            return;
        }

        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        boolean applied = false;

        for (DifficultyConfig.SpecialSpawn rule : rules) {
            if (rule.entityType == null || rule.entityType.isBlank()) {
                continue;
            }
            Identifier ruleId = Identifier.tryParse(rule.entityType.trim());
            if (ruleId == null || !ruleId.equals(typeId)) {
                continue;
            }
            if (rule.chance <= 0.0f || level.getRandom().nextFloat() > rule.chance) {
                continue;
            }

            ParsedTag parsedTag = getParsedTag(rule.nbtTag);
            if (!parsedTag.valid()) {
                warnInvalidTagOnce(typeId, parsedTag, warningSink);
                continue;
            }

            if (mergeEntityNbt(entity, parsedTag.compoundTag(), warningSink)) {
                applied = true;
            }
        }

        if (applied) {
            entity.addTag(TAG_APPLIED);
        }
    }

    private static boolean isSurfaceSpawn(ServerLevel level, BlockPos position) {
        return level.dimension() == Level.OVERWORLD && level.canSeeSkyFromBelowWater(position);
    }

    private static boolean mergeEntityNbt(LivingEntity entity, CompoundTag additions, Consumer<String> warningSink) {
        if (additions == null) {
            return false;
        }

        try {
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
            entity.saveWithoutId(output);
            // Deep merge, as /data merge entity: "equipment" holds every slot since 1.21.5, and a top-level
            // replace would strip the slots the tag does not name.
            CompoundTag merged = output.buildResult().merge(additions);
            entity.load(TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), merged));
            return true;
        } catch (RuntimeException exception) {
            warningSink.accept(
                "Blood Moon specialSpawns: failed to merge nbtTag for " + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()) + ": " + exception.getMessage()
            );
            return false;
        }
    }

    private static ParsedTag getParsedTag(String snbt) {
        String normalized = normalizeSnbt(snbt);
        if (normalized.isEmpty()) {
            return ParsedTag.invalid("nbtTag cannot be blank");
        }

        return PARSED_TAG_CACHE.computeIfAbsent(normalized, BloodMoonSpecialSpawns::parseTag);
    }

    private static ParsedTag parseTag(String snbt) {
        try {
            return ParsedTag.valid(TagParser.parseCompoundFully(snbt));
        } catch (CommandSyntaxException exception) {
            return ParsedTag.invalid(exception.getMessage());
        }
    }

    private static String normalizeSnbt(String snbt) {
        return snbt == null ? "" : snbt.trim();
    }

    private static void warnInvalidTagOnce(Identifier entityType, ParsedTag parsedTag, Consumer<String> warningSink) {
        String key = entityType + "|" + parsedTag.errorMessage();
        if (WARNED_INVALID_TAGS.add(key)) {
            warningSink.accept("Blood Moon specialSpawns: invalid nbtTag for " + entityType + ": " + parsedTag.errorMessage());
        }
    }

    public static void clearParseCache() {
        PARSED_TAG_CACHE.clear();
        WARNED_INVALID_TAGS.clear();
    }

    static ParsedTag parseTagForTests(String snbt) {
        return parseTag(normalizeSnbt(snbt));
    }

    static ParsedTag resolveTagForTests(String snbt) {
        return getParsedTag(snbt);
    }

    static int cacheSizeForTests() {
        return PARSED_TAG_CACHE.size();
    }

    static final class ParsedTag {
        private final CompoundTag compoundTag;
        private final String errorMessage;

        private ParsedTag(CompoundTag compoundTag, String errorMessage) {
            this.compoundTag = compoundTag;
            this.errorMessage = errorMessage;
        }

        static ParsedTag valid(CompoundTag compoundTag) {
            return new ParsedTag(compoundTag, "");
        }

        static ParsedTag invalid(String errorMessage) {
            return new ParsedTag(null, errorMessage == null ? "unknown parse error" : errorMessage);
        }

        boolean valid() {
            return compoundTag != null;
        }

        CompoundTag compoundTag() {
            return compoundTag;
        }

        String errorMessage() {
            return errorMessage;
        }
    }
}

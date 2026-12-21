package net.taczer.betterdifficulty.fabric;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Locale;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.taczer.betterdifficulty.common.api.GameStage;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonAnnounce;

public final class FabricDifficultyCommands {
    private static final SimpleCommandExceptionType INVALID_STAGE = new SimpleCommandExceptionType(
        Component.literal("Invalid stage. Use: normal, expert, master.")
    );

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(
                Commands.literal("betterdifficulty")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.literal("stage")
                        .then(Commands.literal("get")
                            .executes(context -> getStage(context.getSource())))
                        .then(Commands.literal("set")
                            .then(Commands.argument("value", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(new String[] {"normal", "expert", "master"}, builder))
                                .executes(context -> setStage(context.getSource(), StringArgumentType.getString(context, "value"))))))
                    .then(Commands.literal("bloodmoon")
                        .then(Commands.literal("force")
                            .executes(context -> forceBloodMoon(context.getSource())))
                        .then(Commands.literal("stop")
                            .executes(context -> stopBloodMoon(context.getSource()))))
                    .then(Commands.literal("config")
                        .then(Commands.literal("reload")
                            .executes(context -> reloadDifficultyConfig(context.getSource()))))
                    .then(Commands.literal("treasurebag")
                        .then(Commands.literal("reload")
                            .executes(context -> reloadTreasureBags(context.getSource()))))
            )
        );
    }

    private static int getStage(CommandSourceStack source) {
        GameStage stage = FabricDifficultyRuntime.STAGE_SERVICE.getGlobalStage();
        source.sendSuccess(() -> Component.literal("Current global stage: " + stage.name().toLowerCase(Locale.ROOT)), false);
        return 1;
    }

    private static int setStage(CommandSourceStack source, String rawStage) throws CommandSyntaxException {
        GameStage stage = parseStage(rawStage);
        FabricDifficultyRuntime.STAGE_SERVICE.setGlobalStage(stage);
        source.sendSuccess(() -> Component.literal("Global stage updated to: " + stage.name().toLowerCase(Locale.ROOT)), true);
        return 1;
    }

    private static int forceBloodMoon(CommandSourceStack source) {
        if (!FabricDifficultyRuntime.CONFIG.bloodMoon.enabled) {
            source.sendFailure(Component.literal("Blood Moon is disabled in config (blood_moon.enabled = false). Enable it first."));
            return 0;
        }
        FabricDifficultyRuntime.WORLD_STATE.bloodMoonScheduledForNextNight(true);
        FabricDifficultyRuntime.PLATFORM_HOOKS.markWorldStateDirty();
        source.sendSuccess(BloodMoonAnnounce::forced, true);
        return 1;
    }

    private static int stopBloodMoon(CommandSourceStack source) {
        FabricDifficultyRuntime.WORLD_STATE.bloodMoonActive(false);
        FabricDifficultyRuntime.PLATFORM_HOOKS.markWorldStateDirty();
        MinecraftServer server = source.getServer();
        FabricNetworking.broadcastBloodMoonState(server);
        source.sendSuccess(BloodMoonAnnounce::stopped, true);
        return 1;
    }

    private static int reloadTreasureBags(CommandSourceStack source) {
        FabricDifficultyRuntime.ReloadResult result = FabricDifficultyRuntime.reloadTreasureBagConfigs();
        source.sendSuccess(() -> Component.literal(
            "Treasure bag config reloaded. active=" + result.activeBagFiles()
                + ", loaded=" + result.loadedFiles()
                + ", created=" + result.createdFiles()
                + ", warnings=" + result.warningCount()
                + ", dir=" + result.rootDirectory()
        ), true);
        return 1;
    }

    private static int reloadDifficultyConfig(CommandSourceStack source) {
        FabricDifficultyRuntime.ConfigReloadResult result = FabricDifficultyRuntime.reloadDifficultyConfig();
        source.sendSuccess(() -> Component.literal(
            "Difficulty config reloaded. created=" + result.created()
                + ", warnings=" + result.warningCount()
                + ", bloodmoon_stopped=" + result.bloodMoonStopped()
                + ", file=" + result.filePath()
        ), true);
        return 1;
    }

    private static GameStage parseStage(String rawStage) throws CommandSyntaxException {
        return switch (rawStage.toLowerCase(Locale.ROOT)) {
            case "normal" -> GameStage.NORMAL;
            case "expert" -> GameStage.EXPERT;
            case "master" -> GameStage.MASTER;
            default -> throw INVALID_STAGE.create();
        };
    }

    private FabricDifficultyCommands() {}
}

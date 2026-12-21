package net.taczer.betterdifficulty.fabric;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonSyncView;

public final class FabricNetworking {
    private static boolean initialized;

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        PayloadTypeRegistry.clientboundPlay().register(FabricTreasureProgressSyncPayload.TYPE, FabricTreasureProgressSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(FabricBloodMoonPayload.TYPE, FabricBloodMoonPayload.STREAM_CODEC);
    }

    public static void syncAllTreasureProgress(ServerPlayer player) {
        for (TreasureBagType bagType : TreasureBagType.values()) {
            PlayerTreasureProgress.BagProgress bagProgress = FabricDifficultyRuntime.playerProgress(player.getUUID()).bags().get(bagType);
            if (bagProgress == null) {
                continue;
            }
            syncTreasureProgress(player, bagType, bagProgress);
        }
    }

    public static void syncTreasureProgress(ServerPlayer player, TreasureBagType bagType, PlayerTreasureProgress.BagProgress bagProgress) {
        int unlocked = (int) bagProgress.items().stream().filter(PlayerTreasureProgress.ItemProgress::unlocked).count();
        int total = bagProgress.items().size();
        ServerPlayNetworking.send(player, new FabricTreasureProgressSyncPayload(player.getUUID(), bagType, unlocked, total));
    }

    public static void syncBloodMoonState(ServerPlayer player) {
        BloodMoonSyncView view = BloodMoonSyncView.from(FabricDifficultyRuntime.CONFIG, FabricDifficultyRuntime.WORLD_STATE);
        ServerPlayNetworking.send(
            player,
            new FabricBloodMoonPayload(view.active(), view.clientTint(), view.scheduleStart(), view.scheduleEnd())
        );
    }

    public static void broadcastBloodMoonState(MinecraftServer server) {
        BloodMoonSyncView view = BloodMoonSyncView.from(FabricDifficultyRuntime.CONFIG, FabricDifficultyRuntime.WORLD_STATE);
        FabricBloodMoonPayload payload = new FabricBloodMoonPayload(view.active(), view.clientTint(), view.scheduleStart(), view.scheduleEnd());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    private FabricNetworking() {}
}

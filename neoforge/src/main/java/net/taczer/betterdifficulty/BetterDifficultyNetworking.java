package net.taczer.betterdifficulty;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.taczer.betterdifficulty.common.api.PlayerTreasureProgress;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonSyncView;

public final class BetterDifficultyNetworking {
    private static final String PROTOCOL_VERSION = "1";

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToClient(TreasureProgressSyncPayload.TYPE, TreasureProgressSyncPayload.STREAM_CODEC, BetterDifficultyNetworking::handleTreasureProgressSync);
        registrar.playToClient(BloodMoonSyncPayload.TYPE, BloodMoonSyncPayload.STREAM_CODEC, BetterDifficultyNetworking::handleBloodMoonSync);
    }

    public static void syncAllTreasureProgress(ServerPlayer player) {
        for (TreasureBagType bagType : TreasureBagType.values()) {
            PlayerTreasureProgress.BagProgress bagProgress = BetterDifficultyRuntime.playerProgress(player.getUUID()).bags().get(bagType);
            if (bagProgress == null) {
                continue;
            }
            syncTreasureProgress(player, bagType, bagProgress);
        }
    }

    public static void syncTreasureProgress(ServerPlayer player, TreasureBagType bagType, PlayerTreasureProgress.BagProgress bagProgress) {
        int unlocked = (int) bagProgress.items().stream().filter(PlayerTreasureProgress.ItemProgress::unlocked).count();
        int total = bagProgress.items().size();
        PacketDistributor.sendToPlayer(player, new TreasureProgressSyncPayload(player.getUUID(), bagType, unlocked, total));
    }

    private static void handleTreasureProgressSync(TreasureProgressSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() ->
            BetterDifficultyRuntime.updateClientSnapshot(payload.playerId(), payload.bagType(), payload.unlocked(), payload.total())
        );
    }

    private static void handleBloodMoonSync(BloodMoonSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() ->
            BloodMoonClientState.applyFromServer(payload.active(), payload.clientTint(), payload.scheduleStart(), payload.scheduleEnd())
        );
    }

    public static void syncBloodMoonState(ServerPlayer player) {
        BloodMoonSyncView view = BloodMoonSyncView.from(BetterDifficultyRuntime.CONFIG, BetterDifficultyRuntime.WORLD_STATE);
        PacketDistributor.sendToPlayer(
            player,
            new BloodMoonSyncPayload(view.active(), view.clientTint(), view.scheduleStart(), view.scheduleEnd())
        );
    }

    public static void broadcastBloodMoonState(MinecraftServer server) {
        BloodMoonSyncView view = BloodMoonSyncView.from(BetterDifficultyRuntime.CONFIG, BetterDifficultyRuntime.WORLD_STATE);
        BloodMoonSyncPayload payload = new BloodMoonSyncPayload(view.active(), view.clientTint(), view.scheduleStart(), view.scheduleEnd());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    private BetterDifficultyNetworking() {}
}

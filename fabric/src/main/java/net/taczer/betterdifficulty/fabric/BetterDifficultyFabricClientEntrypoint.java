package net.taczer.betterdifficulty.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;

public final class BetterDifficultyFabricClientEntrypoint implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(FabricTreasureProgressSyncPayload.TYPE, (payload, context) ->
            FabricDifficultyRuntime.updateClientSnapshot(payload.playerId(), payload.bagType(), payload.unlocked(), payload.total())
        );
        ClientPlayNetworking.registerGlobalReceiver(FabricBloodMoonPayload.TYPE, (payload, context) -> context.client().execute(() ->
            BloodMoonClientState.applyFromServer(payload.active(), payload.clientTint(), payload.scheduleStart(), payload.scheduleEnd())
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> BloodMoonClientState.clientTick());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> BloodMoonClientState.reset());
    }
}

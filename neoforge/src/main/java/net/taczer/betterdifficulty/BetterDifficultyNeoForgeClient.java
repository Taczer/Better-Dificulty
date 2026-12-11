package net.taczer.betterdifficulty;

import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = BetterDifficultyMod.MOD_ID, value = Dist.CLIENT)
public final class BetterDifficultyNeoForgeClient {
    private BetterDifficultyNeoForgeClient() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        BloodMoonClientState.clientTick();
    }

    @SubscribeEvent
    public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        BloodMoonClientState.reset();
    }
}

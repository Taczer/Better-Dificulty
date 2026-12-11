package net.taczer.betterdifficulty.fabric;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record FabricBloodMoonPayload(boolean active, float clientTint, long scheduleStart, long scheduleEnd) implements CustomPacketPayload {
    public static final Type<FabricBloodMoonPayload> TYPE = new Type<>(BetterDifficultyFabricEntrypoint.id("blood_moon_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FabricBloodMoonPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        FabricBloodMoonPayload::active,
        ByteBufCodecs.FLOAT,
        FabricBloodMoonPayload::clientTint,
        ByteBufCodecs.VAR_LONG,
        FabricBloodMoonPayload::scheduleStart,
        ByteBufCodecs.VAR_LONG,
        FabricBloodMoonPayload::scheduleEnd,
        FabricBloodMoonPayload::new
    );

    @Override
    public Type<FabricBloodMoonPayload> type() {
        return TYPE;
    }
}

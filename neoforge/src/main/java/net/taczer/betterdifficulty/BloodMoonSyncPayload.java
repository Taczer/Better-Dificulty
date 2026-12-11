package net.taczer.betterdifficulty;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BloodMoonSyncPayload(boolean active, float clientTint, long scheduleStart, long scheduleEnd) implements CustomPacketPayload {
    public static final Type<BloodMoonSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BetterDifficultyMod.MOD_ID, "blood_moon_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BloodMoonSyncPayload> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        BloodMoonSyncPayload::active,
        ByteBufCodecs.FLOAT,
        BloodMoonSyncPayload::clientTint,
        ByteBufCodecs.VAR_LONG,
        BloodMoonSyncPayload::scheduleStart,
        ByteBufCodecs.VAR_LONG,
        BloodMoonSyncPayload::scheduleEnd,
        BloodMoonSyncPayload::new
    );

    @Override
    public Type<BloodMoonSyncPayload> type() {
        return TYPE;
    }
}

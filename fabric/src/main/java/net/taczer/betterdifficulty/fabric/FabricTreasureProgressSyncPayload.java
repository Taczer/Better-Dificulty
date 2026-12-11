package net.taczer.betterdifficulty.fabric;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.taczer.betterdifficulty.common.api.TreasureBagType;

public record FabricTreasureProgressSyncPayload(UUID playerId, TreasureBagType bagType, int unlocked, int total) implements CustomPacketPayload {
    public static final Type<FabricTreasureProgressSyncPayload> TYPE = new Type<>(
        BetterDifficultyFabricEntrypoint.id("treasure_progress_sync")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, FabricTreasureProgressSyncPayload> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC,
        FabricTreasureProgressSyncPayload::playerId,
        ByteBufCodecs.VAR_INT,
        payload -> payload.bagType().ordinal(),
        ByteBufCodecs.VAR_INT,
        FabricTreasureProgressSyncPayload::unlocked,
        ByteBufCodecs.VAR_INT,
        FabricTreasureProgressSyncPayload::total,
        (playerId, bagOrdinal, unlocked, total) -> new FabricTreasureProgressSyncPayload(playerId, TreasureBagType.fromOrdinal(bagOrdinal), unlocked, total)
    );

    @Override
    public Type<FabricTreasureProgressSyncPayload> type() {
        return TYPE;
    }
}

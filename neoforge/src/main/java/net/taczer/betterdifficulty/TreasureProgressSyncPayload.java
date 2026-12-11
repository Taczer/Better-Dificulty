package net.taczer.betterdifficulty;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.taczer.betterdifficulty.common.api.TreasureBagType;

public record TreasureProgressSyncPayload(UUID playerId, TreasureBagType bagType, int unlocked, int total) implements CustomPacketPayload {
    public static final Type<TreasureProgressSyncPayload> TYPE = new Type<>(
        ResourceLocation.fromNamespaceAndPath(BetterDifficultyMod.MOD_ID, "treasure_progress_sync")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, TreasureProgressSyncPayload> STREAM_CODEC = StreamCodec.composite(
        UUIDUtil.STREAM_CODEC,
        TreasureProgressSyncPayload::playerId,
        ByteBufCodecs.VAR_INT,
        payload -> payload.bagType().ordinal(),
        ByteBufCodecs.VAR_INT,
        TreasureProgressSyncPayload::unlocked,
        ByteBufCodecs.VAR_INT,
        TreasureProgressSyncPayload::total,
        (playerId, bagOrdinal, unlocked, total) -> new TreasureProgressSyncPayload(playerId, TreasureBagType.fromOrdinal(bagOrdinal), unlocked, total)
    );

    @Override
    public Type<TreasureProgressSyncPayload> type() {
        return TYPE;
    }
}

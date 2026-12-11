package net.taczer.betterdifficulty.common.api;

import java.util.Arrays;
import java.util.List;

/**
 * Lookup helpers for {@link TreasureBagType}.
 * <p>
 * Built-in bags are {@link Enum} constants: add a new constant at the <strong>end</strong> of the enum
 * so existing {@link TreasureBagType#ordinal()} values used in network packets stay stable, then register
 * the item, loot table {@code treasure_bag_<i>idPath</i>}, config file {@code treasure_bags/<i>idPath</i>.json},
 * model, and lang entry.
 * <p>
 * Other mods cannot append to a Java {@code enum} at runtime. To support fully data-driven third-party
 * bags without forking, a future API could replace this enum with string ids + a registration map; the
 * pattern would mirror {@link #byPath(String)} but backed by {@code Map<String, TreasureBagSpec>} instead
 * of {@link TreasureBagType#values()}.
 */
public final class TreasureBagTypes {
    private static final List<TreasureBagType> BUILTIN = List.copyOf(Arrays.asList(TreasureBagType.values()));

    private TreasureBagTypes() {}

    public static List<TreasureBagType> builtinsOrdered() {
        return BUILTIN;
    }

    /**
     * @param path {@link TreasureBagType#idPath()} e.g. {@code "elder"}
     * @return matching type, or {@code null} if unknown
     */
    public static TreasureBagType byPath(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String normalized = path.trim().toLowerCase(java.util.Locale.ROOT);
        for (TreasureBagType type : TreasureBagType.values()) {
            if (type.idPath().equals(normalized)) {
                return type;
            }
        }
        return null;
    }
}

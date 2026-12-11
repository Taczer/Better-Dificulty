package net.taczer.betterdifficulty.fabric;

import com.mojang.logging.LogUtils;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.taczer.betterdifficulty.common.BetterDifficultyCommonBootstrap;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import org.slf4j.Logger;

public final class BetterDifficultyFabricEntrypoint implements ModInitializer {
    public static final String MOD_ID = "betterdifficulty";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final Map<TreasureBagType, Item> TREASURE_BAGS = new EnumMap<>(TreasureBagType.class);

    @Override
    public void onInitialize() {
        BetterDifficultyCommonBootstrap.init("fabric", FabricDifficultyRuntime.CONFIG, FabricDifficultyRuntime.STAGE_SERVICE, FabricDifficultyRuntime.WORLD_STATE);
        registerItems();
        registerCreativeTab();
        FabricNetworking.init();
        FabricGameplayEvents.register();
        FabricDifficultyCommands.register();

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            FabricDifficultyRuntime.bindServer(server);
            FabricDifficultySavedData.get(server);
            LOGGER.info("Loaded BetterDifficulty Fabric runtime for {}", server.getMotd());
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> FabricDifficultyRuntime.unbindServer());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static void registerItems() {
        if (!TREASURE_BAGS.isEmpty()) {
            return;
        }

        TREASURE_BAGS.put(TreasureBagType.ANGLER, registerItem("angler_treasure_bag", new FabricTreasureBagItem(TreasureBagType.ANGLER)));
        TREASURE_BAGS.put(TreasureBagType.ELDER_GUARDIAN, registerItem("elder_guardian_treasure_bag", new FabricTreasureBagItem(TreasureBagType.ELDER_GUARDIAN)));
        TREASURE_BAGS.put(TreasureBagType.ENDER_DRAGON, registerItem("ender_dragon_treasure_bag", new FabricTreasureBagItem(TreasureBagType.ENDER_DRAGON)));
        TREASURE_BAGS.put(TreasureBagType.PILLAGER, registerItem("pillager_treasure_bag", new FabricTreasureBagItem(TreasureBagType.PILLAGER)));
        TREASURE_BAGS.put(TreasureBagType.WARDEN, registerItem("warden_treasure_bag", new FabricTreasureBagItem(TreasureBagType.WARDEN)));
        TREASURE_BAGS.put(TreasureBagType.WITHER, registerItem("wither_treasure_bag", new FabricTreasureBagItem(TreasureBagType.WITHER)));
        TREASURE_BAGS.put(TreasureBagType.ELDER, registerItem("elder_treasure_bag", new FabricTreasureBagItem(TreasureBagType.ELDER)));
    }

    private static Item registerItem(String path, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(path), item);
    }

    private static void registerCreativeTab() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            for (Item item : TREASURE_BAGS.values()) {
                entries.accept(item);
            }
        });
    }
}

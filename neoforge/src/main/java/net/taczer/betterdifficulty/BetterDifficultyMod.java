package net.taczer.betterdifficulty;

import com.mojang.logging.LogUtils;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import net.taczer.betterdifficulty.common.BetterDifficultyCommonBootstrap;
import org.slf4j.Logger;

@Mod(BetterDifficultyMod.MOD_ID)
public final class BetterDifficultyMod {
    public static final String MOD_ID = "betterdifficulty";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final Map<TreasureBagType, DeferredItem<TreasureBagItem>> TREASURE_BAGS = new EnumMap<>(TreasureBagType.class);

    static {
        TREASURE_BAGS.put(TreasureBagType.ANGLER, ITEMS.registerItem("angler_treasure_bag", properties -> new TreasureBagItem(TreasureBagType.ANGLER, properties)));
        TREASURE_BAGS.put(TreasureBagType.ELDER_GUARDIAN, ITEMS.registerItem("elder_guardian_treasure_bag", properties -> new TreasureBagItem(TreasureBagType.ELDER_GUARDIAN, properties)));
        TREASURE_BAGS.put(TreasureBagType.ENDER_DRAGON, ITEMS.registerItem("ender_dragon_treasure_bag", properties -> new TreasureBagItem(TreasureBagType.ENDER_DRAGON, properties)));
        TREASURE_BAGS.put(TreasureBagType.PILLAGER, ITEMS.registerItem("pillager_treasure_bag", properties -> new TreasureBagItem(TreasureBagType.PILLAGER, properties)));
        TREASURE_BAGS.put(TreasureBagType.WARDEN, ITEMS.registerItem("warden_treasure_bag", properties -> new TreasureBagItem(TreasureBagType.WARDEN, properties)));
        TREASURE_BAGS.put(TreasureBagType.WITHER, ITEMS.registerItem("wither_treasure_bag", properties -> new TreasureBagItem(TreasureBagType.WITHER, properties)));
        TREASURE_BAGS.put(TreasureBagType.ELDER, ITEMS.registerItem("elder_treasure_bag", properties -> new TreasureBagItem(TreasureBagType.ELDER, properties)));
    }

    public BetterDifficultyMod(IEventBus modEventBus, ModContainer modContainer) {
        BetterDifficultyCommonBootstrap.init("neoforge", BetterDifficultyRuntime.CONFIG, BetterDifficultyRuntime.STAGE_SERVICE, BetterDifficultyRuntime.WORLD_STATE);
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(BetterDifficultyNetworking::registerPayloads);
        NeoForge.EVENT_BUS.register(new NeoForgeGameplayEvents());
        NeoForge.EVENT_BUS.register(this);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().equals(CreativeModeTabs.COMBAT)) {
            return;
        }
        TREASURE_BAGS.values().forEach(item -> event.accept(item.get()));
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        BetterDifficultyRuntime.bindServer(event.getServer());
        BetterDifficultySavedData.get(event.getServer());
        LOGGER.info("Loaded BetterDifficulty runtime for {}", event.getServer().getMotd());
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        BetterDifficultyRuntime.unbindServer();
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        BetterDifficultyCommands.register(event);
    }
}

package net.taczer.betterdifficulty;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.taczer.betterdifficulty.common.api.TreasureBagType;
import net.taczer.betterdifficulty.common.treasure.TreasureBagDropEngine;

public final class TreasureBagLoots {
    public static List<ItemStack> generate(ServerPlayer player, TreasureBagType bagType) {
        TreasureBagDropEngine.ResolvedBagFile customFile = BetterDifficultyRuntime.CUSTOM_TREASURE_BAG_FILES.get(bagType);
        if (customFile != null) {
            return TreasureBagDropEngine.generate(customFile, player.getRandom());
        }

        ServerLevel level = player.serverLevel();
        ResourceLocation lootId = ResourceLocation.fromNamespaceAndPath(BetterDifficultyMod.MOD_ID, "gameplay/treasure_bag_" + bagType.idPath());
        ResourceKey<LootTable> lootKey = ResourceKey.create(Registries.LOOT_TABLE, lootId);
        LootTable lootTable = level.getServer().reloadableRegistries().getLootTable(lootKey);

        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.THIS_ENTITY, player)
            .withParameter(LootContextParams.ORIGIN, player.position())
            .create(LootContextParamSets.GIFT);

        List<ItemStack> generated = new ArrayList<>(lootTable.getRandomItems(params));
        if (generated.isEmpty()) {
            generated.addAll(fallbackLoot(player, bagType));
        }
        return generated;
    }

    private static List<ItemStack> fallbackLoot(ServerPlayer player, TreasureBagType bagType) {
        List<ItemStack> loot = new ArrayList<>();
        switch (bagType) {
            case ANGLER -> {
                loot.add(new ItemStack(Items.COD, 4));
                loot.add(new ItemStack(Items.PRISMARINE_SHARD, 2));
            }
            case ELDER_GUARDIAN -> {
                loot.add(new ItemStack(Items.PRISMARINE_CRYSTALS, 5));
                loot.add(new ItemStack(Items.SPONGE, 1));
            }
            case ENDER_DRAGON -> {
                loot.add(new ItemStack(Items.DRAGON_BREATH, 2));
                loot.add(new ItemStack(Items.ENDER_PEARL, 8));
            }
            case PILLAGER -> {
                loot.add(new ItemStack(Items.EMERALD, 5));
                loot.add(new ItemStack(Items.CROSSBOW, 1));
            }
            case WARDEN -> {
                loot.add(new ItemStack(Items.ECHO_SHARD, 2));
                loot.add(new ItemStack(Items.SCULK_CATALYST, 1));
            }
            case WITHER -> {
                loot.add(new ItemStack(Items.NETHER_STAR, 1));
                loot.add(new ItemStack(Items.BLAZE_ROD, 4));
            }
            case ELDER -> {
                loot.add(new ItemStack(Items.NETHERITE_SCRAP, 1));
                loot.add(new ItemStack(Items.DIAMOND, 4));
                loot.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 4));
            }
        }
        return loot;
    }

    private TreasureBagLoots() {}
}

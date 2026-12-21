package net.taczer.betterdifficulty;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.taczer.betterdifficulty.common.api.TreasureBagType;

public final class TreasureBagItem extends Item {
    private final TreasureBagType bagType;

    public TreasureBagItem(TreasureBagType bagType, Item.Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.UNCOMMON));
        this.bagType = bagType;
    }

    public TreasureBagType bagType() {
        return this.bagType;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        List<ItemStack> generatedLoot = TreasureBagLoots.generate(serverPlayer, this.bagType);
        for (ItemStack reward : generatedLoot) {
            if (!player.addItem(reward)) {
                player.drop(reward, false);
            }
        }

        List<String> generatedIds = generatedLoot.stream()
            .map(itemStack -> BuiltInRegistries.ITEM.getKey(itemStack.getItem()).toString())
            .toList();

        BetterDifficultyRuntime.TREASURE_SERVICE.openBag(serverPlayer.getUUID(), this.bagType, generatedIds);

        level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
        stack.shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        BetterDifficultyRuntime.ProgressSnapshot snapshot = BetterDifficultyRuntime.CLIENT_PROGRESS
            .getOrDefault(minecraft.player.getUUID(), java.util.Map.of())
            .get(this.bagType);

        if (snapshot != null) {
            tooltip.accept(Component.translatable(
                "item.betterdifficulty.treasure_bag.progress",
                snapshot.unlocked(),
                snapshot.total()
            ).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.accept(Component.translatable("item.betterdifficulty.treasure_bag.progress_unknown").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}

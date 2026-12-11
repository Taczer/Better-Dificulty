package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.taczer.betterdifficulty.common.BetterDifficultyCommonBootstrap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Game stage and Blood Moon raise the clamped regional difficulty, as in Majrusz's Progressive Difficulty. Vanilla uses
 * it for mob armor, enchantments and effects; the mod scales deadlier explosions and enderman teleports by it.
 */
@Mixin(DifficultyInstance.class)
public abstract class MixinDifficultyInstance {
    @Inject(method = "getSpecialMultiplier", at = @At("RETURN"), cancellable = true)
    private void betterdifficulty$addStagePenalty(CallbackInfoReturnable<Float> callback) {
        float penalty = BetterDifficultyCommonBootstrap.config().crdPenalty(
            BetterDifficultyCommonBootstrap.globalStage(), BetterDifficultyCommonBootstrap.bloodMoonActive());
        if (penalty != 0.0f) {
            callback.setReturnValue(Mth.clamp(callback.getReturnValueF() + penalty, 0.0f, 1.0f));
        }
    }
}

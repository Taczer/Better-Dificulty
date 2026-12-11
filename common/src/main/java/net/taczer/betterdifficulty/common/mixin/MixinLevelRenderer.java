package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class MixinLevelRenderer {
    @Inject(
        method = "renderSky",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/resources/ResourceLocation;)V", ordinal = 1),
        require = 0
    )
    private void betterdifficulty$moonTint(CallbackInfo ci) {
        if (!BloodMoonClientState.isVisualActive()) {
            return;
        }
        float alpha = com.mojang.blaze3d.systems.RenderSystem.getShaderColor()[3];
        // Legacy lumien.bloodmoon moonColorHook(): constant red moon while Blood Moon is active.
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(0.8f, 0.0f, 0.0f, alpha);
    }
}

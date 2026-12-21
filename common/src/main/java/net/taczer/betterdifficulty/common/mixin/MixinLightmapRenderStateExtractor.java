package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.util.Mth;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blood Moon takes green and blue out of the sky light colour (in 1.21.1 the first colour vector of the light texture). */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class MixinLightmapRenderStateExtractor {
    @Inject(method = "extract", at = @At("TAIL"))
    private void betterdifficulty$bloodMoonLight(LightmapRenderState renderState, float partialTicks, CallbackInfo ci) {
        float pulse = BloodMoonClientState.getColorRatio();
        if (!renderState.needsUpdate || pulse <= 0.0f) {
            return;
        }

        // Legacy behavior approximation from lumien.bloodmoon:
        // green  -= var4 * lightSub * (sin / 2 + 1)
        // blue   -= var4 * lightSub * 2.3
        // with lightSub = sin * 150.0
        float legacyLightSub = pulse * 150.0f;
        float greenMultiplier = Mth.clamp(1.0f - (legacyLightSub * (pulse * 0.5f + 1.0f) / 255.0f), 0.0f, 1.0f);
        float blueMultiplier = Mth.clamp(1.0f - (legacyLightSub * 2.3f / 255.0f), 0.0f, 1.0f);
        Vector3fc light = renderState.skyLightColor;
        renderState.skyLightColor = new Vector3f(light.x(), light.y() * greenMultiplier, light.z() * blueMultiplier);
    }
}

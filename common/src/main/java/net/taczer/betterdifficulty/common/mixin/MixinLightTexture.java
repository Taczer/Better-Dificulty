package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LightTexture.class)
public abstract class MixinLightTexture {
    @ModifyVariable(
        method = "updateLightTexture(F)V",
        at = @At(value = "STORE"),
        ordinal = 0
    )
    private Vector3f betterdifficulty$bloodMoonLight(Vector3f light) {
        float pulse = BloodMoonClientState.getColorRatio();
        if (pulse <= 0.0f) {
            return light;
        }

        // Legacy behavior approximation from lumien.bloodmoon:
        // green  -= var4 * lightSub * (sin / 2 + 1)
        // blue   -= var4 * lightSub * 2.3
        // with lightSub = sin * 150.0
        float legacyLightSub = pulse * 150.0f;
        float greenMultiplier = Mth.clamp(1.0f - (legacyLightSub * (pulse * 0.5f + 1.0f) / 255.0f), 0.0f, 1.0f);
        float blueMultiplier = Mth.clamp(1.0f - (legacyLightSub * 2.3f / 255.0f), 0.0f, 1.0f);
        return new Vector3f(light.x, light.y * greenMultiplier, light.z * blueMultiplier);
    }
}

package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blood Moon reddens the sky colour attribute, layered on top of vanilla's lightning flash. The sky and the atmospheric
 * fog both read this attribute, as the sky colour and the fog blend did before 1.21.11.
 */
@Mixin(ClientLevel.class)
public abstract class MixinClientLevel {
    @Inject(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
    private void betterdifficulty$bloodMoonSky(
        EnvironmentAttributeSystem.Builder builder, CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> cir
    ) {
        builder.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (skyColor, cacheTickId) -> {
            float addRed = BloodMoonClientState.getSkyRedAdd();
            if (addRed <= 0.0f) {
                return skyColor;
            }
            int red = Math.min(255, ARGB.red(skyColor) + Math.round(addRed * 255.0f));
            return ARGB.color(ARGB.alpha(skyColor), red, ARGB.green(skyColor), ARGB.blue(skyColor));
        });
    }
}

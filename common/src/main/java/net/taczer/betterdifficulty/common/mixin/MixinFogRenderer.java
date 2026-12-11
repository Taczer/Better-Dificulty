package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class MixinFogRenderer {
    private static @Shadow float fogRed;
    private static @Shadow float fogGreen;
    private static @Shadow float fogBlue;

    @Inject(method = "setupColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/ClientLevel;IF)V", at = @At("TAIL"))
    private static void betterdifficulty$bloodMoonFog(Camera camera, float partialTick, ClientLevel level, int i, float f, CallbackInfo ci) {
        float remove = BloodMoonClientState.getFogRemove();
        if (remove <= 0.0f) {
            return;
        }
        fogRed = Math.max(0.0f, fogRed - remove);
        fogGreen = Math.max(0.0f, fogGreen - remove);
        fogBlue = Math.max(0.0f, fogBlue - remove);
    }
}

package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class MixinFogRenderer {
    @Inject(method = "computeFogColor", at = @At("TAIL"))
    private void betterdifficulty$bloodMoonFog(
        Camera camera, float partialTicks, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f dest, CallbackInfo ci
    ) {
        float remove = BloodMoonClientState.getFogRemove();
        if (remove <= 0.0f) {
            return;
        }
        dest.set(Math.max(0.0f, dest.x - remove), Math.max(0.0f, dest.y - remove), Math.max(0.0f, dest.z - remove), dest.w);
    }
}

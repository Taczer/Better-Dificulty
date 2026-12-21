package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.client.renderer.SkyRenderer;
import net.taczer.betterdifficulty.common.bloodmoon.BloodMoonClientState;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(SkyRenderer.class)
public abstract class MixinSkyRenderer {
    @ModifyArg(
        method = "renderMoon",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/DynamicUniforms;writeTransform(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"
        ),
        index = 1,
        require = 0
    )
    private Vector4fc betterdifficulty$moonTint(Vector4fc color) {
        if (!BloodMoonClientState.isVisualActive()) {
            return color;
        }
        // Legacy lumien.bloodmoon moonColorHook(): constant red moon while Blood Moon is active.
        return new Vector4f(0.8f, 0.0f, 0.0f, color.w());
    }
}

package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import net.taczer.betterdifficulty.common.feature.DeadlierExplosions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerExplosion.class)
public abstract class MixinExplosion {
    @Shadow @Final @Mutable private float radius;
    @Shadow @Final @Mutable private boolean fire;
    @Shadow @Final private Explosion.BlockInteraction blockInteraction;
    @Shadow @Final private ServerLevel level;
    @Shadow @Final private Vec3 center;

    @Inject(method = "explode", at = @At("HEAD"))
    private void betterdifficulty$deadlierExplosions(CallbackInfoReturnable<Integer> callback) {
        // Wind charges (TRIGGER_BLOCK) only push and flip switches; they should not grow or start fires.
        if (this.blockInteraction == Explosion.BlockInteraction.TRIGGER_BLOCK) {
            return;
        }
        DeadlierExplosions.Result result = DeadlierExplosions.apply(this.level, this.center.x, this.center.y, this.center.z, this.radius, this.fire);
        if (result != null) {
            this.radius = result.radius();
            this.fire = result.fire();
        }
    }
}

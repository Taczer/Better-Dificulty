package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.taczer.betterdifficulty.common.feature.DeadlierExplosions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
public abstract class MixinExplosion {
    @Shadow @Final @Mutable private float radius;
    @Shadow @Final @Mutable private boolean fire;
    @Shadow @Final private Explosion.BlockInteraction blockInteraction;
    @Shadow @Final private Level level;
    @Shadow @Final private double x;
    @Shadow @Final private double y;
    @Shadow @Final private double z;

    @Inject(method = "explode", at = @At("HEAD"))
    private void betterdifficulty$deadlierExplosions(CallbackInfo callback) {
        // Wind charges (TRIGGER_BLOCK) only push and flip switches; they should not grow or start fires.
        if (this.blockInteraction == Explosion.BlockInteraction.TRIGGER_BLOCK) {
            return;
        }
        DeadlierExplosions.Result result = DeadlierExplosions.apply(this.level, this.x, this.y, this.z, this.radius, this.fire);
        if (result != null) {
            this.radius = result.radius();
            this.fire = result.fire();
        }
    }
}

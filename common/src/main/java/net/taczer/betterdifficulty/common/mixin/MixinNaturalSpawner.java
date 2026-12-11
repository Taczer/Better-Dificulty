package net.taczer.betterdifficulty.common.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.NaturalSpawner;
import net.taczer.betterdifficulty.common.spawn.SpawnBlocker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The spawn blocker hooks the natural spawn check only: spawners, eggs, summons and conversions are untouched. */
@Mixin(NaturalSpawner.class)
public abstract class MixinNaturalSpawner {
    @Inject(method = "isValidPositionForMob", at = @At("HEAD"), cancellable = true)
    private static void betterdifficulty$spawnBlocker(ServerLevel level, Mob mob, double distanceToPlayer, CallbackInfoReturnable<Boolean> callback) {
        if (SpawnBlocker.blocksNaturalSpawn(level, mob)) {
            callback.setReturnValue(false);
        }
    }
}

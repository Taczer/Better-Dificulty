package net.taczer.betterdifficulty.fabric.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.taczer.betterdifficulty.fabric.FabricGameplayEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fabric's ENTITY_LOAD cannot tell a new entity from one loaded with its chunk. Every new entity passes through
 * addFreshEntity, so it is marked here and the load handler consumes the mark (NeoForge has loadedFromDisk()).
 */
@Mixin(ServerLevel.class)
public abstract class MixinServerLevel {
    @Inject(method = "addFreshEntity", at = @At("HEAD"))
    private void betterdifficulty$markFresh(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        entity.addTag(FabricGameplayEvents.TAG_FRESH);
    }
}

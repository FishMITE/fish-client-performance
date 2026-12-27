package com.pixulse.mixin;

import com.pixulse.FishClientPerformance;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Runs for both single-player worlds and dedicated servers.
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "initialWorldChunkLoad", at = @At("RETURN"))
    private void fish_client_performance$onWorldReady(CallbackInfo ci) {
        FishClientPerformance.LOGGER.info("World is ready!");
    }
}

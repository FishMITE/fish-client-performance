package com.pixulse.mixin.client;

import com.pixulse.FishClientPerformanceClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftClientMixin {
    @Inject(method = "startGame", at = @At("RETURN"))
    private void fish_client_performance$onResourcesReady(CallbackInfo ci) {
        FishClientPerformanceClient.onResourcesReady((Minecraft) (Object) this);
    }
}

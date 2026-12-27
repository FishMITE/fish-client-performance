// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.game.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import com.pixulse.raytracing.game.RayTracingSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "refreshResources()V", at = @At("RETURN"))
    private void fish$reloadMaterials(CallbackInfo ci) {
        if (RayTracingSession.CINEMATIC) RayTracingSession.reset();
    }

    @Inject(method = "loadWorld(Lnet/minecraft/client/multiplayer/WorldClient;Ljava/lang/String;)V", at = @At("HEAD"))
    private void fish$reset(WorldClient world, String message, CallbackInfo ci) {
        RayTracingSession.reset();
    }
}

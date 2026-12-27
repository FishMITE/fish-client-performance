// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.game.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.Entity;
import net.minecraft.client.renderer.entity.Render;
import org.lwjglx.opengl.Display;
import com.pixulse.raytracing.game.RayTracingSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Render.class)
public abstract class RenderMixin {
    // Mark only the vanilla shadow decal. Preserve the separate fire overlay.
    @WrapOperation(method = "doRenderShadowAndFire(Lnet/minecraft/entity/Entity;DDDFF)V", expect = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/Render;renderShadow(Lnet/minecraft/entity/Entity;DDDFF)V"))
    private void fish$shadow(Render renderer, Entity entity, double x, double y, double z,
                             float opacity, float tick, Operation<Void> original) {
        if (!RayTracingSession.RTX || !Display.isVulkan()) {
            original.call(renderer,entity,x,y,z,opacity,tick);
            return;
        }
        Display.rtxModel(Integer.toUnsignedLong(entity.entityId),3,0);
        try { original.call(renderer,entity,x,y,z,opacity,tick); }
        finally { Display.rtxModel(0,0,0); }
    }
}

// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.game.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.client.renderer.culling.ICamera;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.util.Vec3;
import org.lwjglx.opengl.Display;
import com.pixulse.raytracing.game.DynamicLightTracker;
import com.pixulse.raytracing.game.RayTracingSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Scope only world draws. GUI previews also use RenderManager. */
@Mixin(RenderGlobal.class)
public abstract class RenderGlobalMixin {
    @WrapOperation(method = "renderEntities(Lnet/minecraft/util/Vec3;Lnet/minecraft/client/renderer/culling/ICamera;F)V", expect = 2,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/RenderManager;renderEntity(Lnet/minecraft/entity/Entity;F)V"))
    private void fish$model(RenderManager renderer, Entity entity, float tick, Operation<Void> original) {
        if (!RayTracingSession.RTX || !Display.isVulkan() || entity.isInvisible()
                || !(entity instanceof EntityLivingBase || entity instanceof EntityItem)) {
            original.call(renderer,entity,tick);
            return;
        }
        int material = entity instanceof EntityItem item ? DynamicLightTracker.material(item.getEntityItem()) : 0;
        Display.rtxModel(Integer.toUnsignedLong(entity.entityId),1,material);
        try { original.call(renderer,entity,tick); }
        finally { Display.rtxModel(0,0,0); }
    }

    @WrapOperation(method = "renderEntities(Lnet/minecraft/util/Vec3;Lnet/minecraft/client/renderer/culling/ICamera;F)V", expect = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/tileentity/TileEntityRenderer;renderTileEntity(Lnet/minecraft/tileentity/TileEntity;F)V"))
    private void fish$tile(TileEntityRenderer renderer, TileEntity tile, float tick, Operation<Void> original) {
        if (!RayTracingSession.RTX || !Display.isVulkan()) {
            original.call(renderer,tile,tick);
            return;
        }
        long key = Long.MIN_VALUE | Integer.toUnsignedLong(System.identityHashCode(tile));
        Display.rtxModel(key,1,0);
        try { original.call(renderer,tile,tick); }
        finally { Display.rtxModel(0,0,0); }
    }
}

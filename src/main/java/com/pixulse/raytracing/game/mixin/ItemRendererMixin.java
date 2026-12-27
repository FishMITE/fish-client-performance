// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.game.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.item.ItemStack;
import org.lwjglx.opengl.Display;
import com.pixulse.raytracing.game.DynamicLightTracker;
import com.pixulse.raytracing.game.RayTracingSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    // Use the actually rendered stack during equip transitions. Keep skin separate from tool material.
    @WrapOperation(method = "renderItemInFirstPerson(F)V", expect = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemRenderer;renderItem(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;I)V"))
    private void fish$held(ItemRenderer renderer, EntityLivingBase owner, ItemStack stack, int pass,
                           Operation<Void> original) {
        if (!RayTracingSession.RTX || !Display.isVulkan()) {
            original.call(renderer,owner,stack,pass);
            return;
        }
        Display.rtxModel(1L + pass,2,DynamicLightTracker.material(stack));
        try { original.call(renderer,owner,stack,pass); }
        finally { Display.rtxModel(0,0,0); }
    }
}

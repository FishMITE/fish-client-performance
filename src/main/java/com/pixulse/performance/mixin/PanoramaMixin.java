// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.performance.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiMainMenu.class)
public abstract class PanoramaMixin extends GuiScreen {
    // Each initGui would otherwise register another permanent 256x256 background in TextureManager.
    @Unique private static ResourceLocation fish$panorama;

    @WrapOperation(method = "initGui", at = @At(value = "NEW", target = "(II)Lnet/minecraft/client/renderer/texture/DynamicTexture;"))
    private DynamicTexture fish$reusePanorama(int width, int height, Operation<DynamicTexture> original) {
        if (width == 256 && height == 256 && fish$panorama != null
                && mc.getTextureManager().getTexture(fish$panorama) instanceof DynamicTexture texture) return texture;
        return original.call(width, height);
    }

    @WrapOperation(method = "initGui", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/TextureManager;getDynamicTextureLocation(Ljava/lang/String;Lnet/minecraft/client/renderer/texture/DynamicTexture;)Lnet/minecraft/util/ResourceLocation;"))
    private ResourceLocation fish$registerPanorama(TextureManager manager, String name, DynamicTexture texture,
                                                   Operation<ResourceLocation> original) {
        if (!"background".equals(name)) return original.call(manager, name, texture);
        if (fish$panorama == null || manager.getTexture(fish$panorama) != texture)
            fish$panorama = original.call(manager, name, texture);
        return fish$panorama;
    }
}

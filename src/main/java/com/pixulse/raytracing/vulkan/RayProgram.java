// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.vulkan;

import org.lwjglx.graphics.LightingProgram;
import org.lwjglx.graphics.LightingProgram.Compute;
import org.lwjglx.graphics.LightingProgram.Variant;

public record RayProgram(String mode) implements LightingProgram.Provider {
    @Override public LightingProgram.TraceSettings settings(boolean materialMaps, boolean materials) {
        return new TraceOptions().settings(materialMaps, materials);
    }

    @Override public int sceneOptions(int flags, boolean water, boolean emitters, float rain) {
        return TraceOptions.sceneOptions(flags, water, emitters, rain);
    }

    @Override public org.lwjglx.vulkan.PostPass newPostPass() { return new RtxPost(); }
    @Override public org.lwjglx.vulkan.DynamicGeometry newGeometry() { return new RtxDynamicScene(); }
    @Override public org.lwjglx.vulkan.RayPipeline.Reconstruction newReconstruction() { return new RtxReconstruction(); }
    @Override public org.lwjglx.vulkan.RayPipeline.Sun newSun(org.lwjglx.vulkan.VulkanContext context) {
        return new NativeSun(context);
    }

    @Override public org.lwjglx.vulkan.RayPipeline newPipeline(org.lwjglx.vulkan.VulkanContext context) {
        return new RtxPathTracer(context);
    }
    @Override public RtxScene newScene() { return new RtxScene(); }
    @Override public RtxSceneBudget newBudget() { return new RtxSceneBudget(); }

    @Override public String fragment(Variant variant, boolean cinematic, boolean quality,
                                     boolean metal, boolean temporal, boolean scaled) {
        return switch (variant) {
            case HDR10 -> "hdr10.frag.spv";
            case RELIGHT -> "relight.frag.spv";
            case TONEMAP -> "tonemap" + (temporal ? "-taa" : "")
                    + (scaled ? "-scaled" : "") + ".frag.spv";
            case BOUNCE -> "bounce.frag.spv";
            case COMPOSITE -> quality ? "composite-quality.frag.spv" : "composite.frag.spv";
            case WATER -> quality ? "legacy-water-quality.frag.spv" : "legacy-water.frag.spv";
            case WATER_POSITION -> "legacy-water-position.frag.spv";
            case WATER_HDR -> "legacy-water-cinematic.frag.spv";
            case WATER_NATIVE -> metal ? "legacy-water-metal.frag.spv" : "legacy-water-khr.frag.spv";
            case DETAILED -> "legacy-lighting.frag.spv";
            case GBUFFER -> cinematic ? "legacy-gbuffer-cinematic.frag.spv" : "legacy-gbuffer.frag.spv";
            case GRID -> "legacy-grid.frag.spv";
            case BASE -> throw new IllegalArgumentException("Base shaders belong to the renderer");
        };
    }

    @Override public Compute compute(boolean cinematic, boolean quality, boolean gi, boolean subcell,
                                     boolean nearAO, boolean nearProbes, boolean split) {
        String suffix = subcell ? "-subcell" : nearAO ? "-ao" : nearProbes ? "-near" : "";
        suffix += "-cinematic.comp.spv";
        String shadow = cinematic ? "shadow" + (split ? "-split" : "") + suffix
                : quality ? "shadow-quality.comp.spv" : gi ? "shadow-gi.comp.spv" : "shadow.comp.spv";
        return new Compute("probe" + suffix, shadow);
    }
}

// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.vulkan;

import org.lwjglx.graphics.LightingProgram;
import org.lwjglx.graphics.LightingProgram.Compute;
import org.lwjglx.graphics.LightingProgram.Variant;

public record RayProgram(String mode) implements LightingProgram.Provider {
    @Override public boolean profiling() { return Boolean.getBoolean("fish.profile"); }
    @Override public boolean minimalProfile() { return Boolean.getBoolean("fish.profile.minimal"); }
    @Override public boolean terrainBatch() { return Boolean.getBoolean("fish.vulkan.terrainBatch"); }
    @Override public boolean terrainBudget() { return Boolean.getBoolean("fish.vulkan.terrainBudget"); }

    @Override public boolean enabled(LightingProgram.Feature feature) {
        String property = switch (feature) {
            case ADAPTIVE_PROBES -> "fish.rt.adaptiveProbes";
            case AUTO_EXPOSURE -> "fish.rtx.autoExposure";
            case CAUSTICS -> "fish.rt.caustics";
            case CONTACT_SHADOWS -> "fish.rt.contactShadows";
            case DEEP_BOUNCE -> "fish.rt.deepBounce";
            case DYNAMIC_STATS -> "fish.rtx.dynamicStats";
            case EXPOSURE_RAMP -> "fish.rt.exposureRamp";
            case FAST_PROBES -> "fish.rt.fastProbes";
            case FIXED_EXPOSURE -> "fish.rt.fixedExposure";
            case FOLIAGE -> "fish.rt.foliage";
            case FOLIAGE_AA -> "fish.rt.foliageAA";
            case HDR10 -> "fish.rtx.hdr10";
            case HIGHLIGHT_COMPRESSION -> "fish.rt.highlightCompression";
            case MATERIALS -> "fish.rt.materials";
            case MATERIAL_MAPS -> "fish.rt.materialMaps";
            case METAL_LIBRARY -> "fish.rt.metalLibrary";
            case NEAR_AO -> "fish.rt.nearAO";
            case NEAR_PROBES -> "fish.rt.nearProbes";
            case PROBES -> "fish.rt.probes";
            case REFLECTION_HISTORY -> "fish.rt.reflectionHistory";
            case REFRACTION -> "fish.rt.refraction";
            case RESERVOIRS -> "fish.rt.reservoirs";
            case ROUGH_REFLECTIONS -> "fish.rt.roughReflections";
            case RTX_FIXED_EXPOSURE -> "fish.rtx.fixedExposure";
            case SECOND_BOUNCE -> "fish.rt.secondBounce";
            case SKY_TRANSPORT -> "fish.rt.skyTransport";
            case SPATIAL_LIGHTS -> "fish.rt.spatialLights";
            case SPLIT_DENOISE -> "fish.rt.splitDenoise";
            case SUBCELL_PROBES -> "fish.rt.subcellProbes";
            case SUN_SHAFTS -> "fish.rt.sunShafts";
            case TAA -> "fish.rt.taa";
            case TEMPORAL_UPSCALE -> "fish.rt.temporalUpscale";
            case THIRD_BOUNCE -> "fish.rt.thirdBounce";
            case WATER_OPTICS -> "fish.rt.waterOptics";
            case WIND -> "fish.rt.wind";
        };
        String value = System.getProperty(property);
        if (feature == LightingProgram.Feature.METAL_LIBRARY) return value != null;
        return feature.defaultEnabled ? !"false".equalsIgnoreCase(value) : Boolean.parseBoolean(value);
    }

    @Override public float renderScale() {
        return scale(System.getProperty("fish.rt.renderScale", "1"));
    }

    static float scale(String value) {
        try {
            float scale = Float.parseFloat(value);
            if (scale >= .5f && scale <= 1) return scale;
        } catch (NumberFormatException ignored) {}
        System.err.println("Fish Client Performance ignoring fish.rt.renderScale=" + value + " (expected 0.5 to 1.0)");
        return 1;
    }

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

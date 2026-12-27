// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.vulkan;

import org.lwjglx.graphics.LightingProgram.TraceSettings;

final class TraceOptions {
    private static final int PBR = 4096;
    private static final int WET = 1 << 16, TRANSMISSION = 1 << 17, VOLUME = 1 << 18;
    private final boolean photo = "photo".equalsIgnoreCase(System.getProperty("fish.rtx.preset", "extreme"));
    private final int depth = Math.clamp(Integer.getInteger("fish.rtx.depth", photo ? 16 : 8), 1, 16);
    private final int limit = Math.clamp(Integer.getInteger("fish.rtx.samples", photo ? 4096 : 128), 1, 4096);
    private final int captureSamples = Math.clamp(Integer.getInteger("fish.rtx.captureSamples", 256), 1, limit);
    private final int spp = Math.clamp(Integer.getInteger("fish.rtx.spp", 2), 1, 8);
    private final int debug = switch (System.getProperty("fish.rtx.debug", "")) {
        case "albedo" -> 1;
        case "normal" -> 2;
        case "coverage" -> 3;
        case "material" -> 4;
        case "lights" -> 5;
        case "actors" -> 6;
        case "pbr" -> 7;
        case "restir" -> 8;
        case "giReuse" -> 9;
        case "wetness" -> 10;
        case "transmission" -> 11;
        case "localFog" -> 12;
        case "motion" -> 13;
        case "lod" -> 14;
        default -> 0;
    };
    private final boolean weather = enabled("weather") && !photo && debug == 0;
    private final boolean parallax = enabled("parallax") && enabled("pbr");
    private final boolean motion = enabled("motion") && !photo && (debug == 0 || debug == 13);
    private final float aperture = photo && debug == 0 ? lensValue("aperture",0,0,.25f) : 0;
    private final float focus = lensValue("focus",6,.25f,256);
    private static float lensValue(String key, float fallback, float min, float max) {
        try {
            float value = Float.parseFloat(System.getProperty("fish.rtx."+key,""));
            return Float.isFinite(value) ? Math.clamp(value,min,max) : fallback;
        } catch (NumberFormatException ignored) { return fallback; }
    }
    private final boolean denoise = debug == 0 && !"false".equalsIgnoreCase(System.getProperty("fish.rtx.denoise"));
    private final boolean waterRequested = debug != 3 && !"false".equalsIgnoreCase(System.getProperty("fish.rtx.water"));
    private final boolean adaptive = !"false".equalsIgnoreCase(System.getProperty("fish.rtx.adaptiveFilter"));
    private static boolean enabled(String name) {
        return !"false".equalsIgnoreCase(System.getProperty("fish.rtx." + name));
    }


    TraceSettings settings(boolean materialMaps, boolean materials) {
        int options = (enabled("pbr") && materialMaps ? PBR : 0)
                | (enabled("wetness") && materials ? WET : 0)
                | (enabled("transmission") ? TRANSMISSION : 0)
                | (enabled("localFog") ? VOLUME : 0)
                | (!"false".equalsIgnoreCase(System.getProperty("fish.rtx.glass")) && debug != 3 ? 2 : 0)
                | (!"false".equalsIgnoreCase(System.getProperty("fish.rtx.lights")) ? 4 : 0)
                | (!"false".equalsIgnoreCase(System.getProperty("fish.rtx.atmosphere")) ? 8 : 0)
                | (!"false".equalsIgnoreCase(System.getProperty("fish.rtx.clouds")) ? 16 : 0)
                | (!"false".equalsIgnoreCase(System.getProperty("fish.rtx.shafts")) ? 32 : 0)
                | (!"false".equalsIgnoreCase(System.getProperty("fish.rtx.caustics")) ? 64 : 0);
        return new TraceSettings(photo, depth, limit, captureSamples, spp, debug, weather, parallax, motion,
                aperture, focus, denoise, waterRequested, adaptive, enabled("restir"), enabled("giReuse"),
                enabled("post"), Boolean.getBoolean("fish.rtx.dynamicStats"), options);
    }

    static int sceneOptions(int flags, boolean water, boolean emitters, float rain) {
        if (!emitters || (flags & 12) != 12) flags &= ~VOLUME;
        if (!(rain > 0)) flags &= ~WET;
        if (!water && (flags & 2) == 0) flags &= ~TRANSMISSION;
        return flags;
    }

}

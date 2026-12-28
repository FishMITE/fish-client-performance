package com.pixulse.video;

import net.xiaoyu233.fml.config.ConfigValue;
import net.xiaoyu233.fml.config.VideoSettingsRegistry;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.moddedmite.fishloader.config.VideoSettings.VIDEO;

/** Client settings read before the transformer and LWJGL select their backends. */
public enum VideoOption {
    BATCH(org.moddedmite.fishloader.config.VideoSettings.BATCH, "fish.vulkan.terrainBatch", false, "batch"),
    BUDGET(PerformanceSettings.BUDGET, "fish.vulkan.terrainBudget", false, "budget"),
    RT_TAA(PerformanceSettings.RT_TAA, "fish.rt.taa", true, "rt.taa"),
    RT_TEMPORAL_UPSCALE(PerformanceSettings.RT_TEMPORAL_UPSCALE, "fish.rt.temporalUpscale", true, "rt.temporal_upscale"),
    RT_SUN_SHAFTS(PerformanceSettings.RT_SUN_SHAFTS, "fish.rt.sunShafts", true, "rt.sun_shafts"),
    RT_WATER_OPTICS(PerformanceSettings.RT_WATER_OPTICS, "fish.rt.waterOptics", true, "rt.water_optics"),
    RT_REFRACTION(PerformanceSettings.RT_REFRACTION, "fish.rt.refraction", true, "rt.refraction"),
    RT_CAUSTICS(PerformanceSettings.RT_CAUSTICS, "fish.rt.caustics", true, "rt.caustics"),
    RT_MATERIALS(PerformanceSettings.RT_MATERIALS, "fish.rt.materials", true, "rt.materials"),
    RT_MATERIAL_MAPS(PerformanceSettings.RT_MATERIAL_MAPS, "fish.rt.materialMaps", true, "rt.material_maps"),
    RT_ROUGH_REFLECTIONS(PerformanceSettings.RT_ROUGH_REFLECTIONS, "fish.rt.roughReflections", true, "rt.rough_reflections"),
    RT_REFLECTION_HISTORY(PerformanceSettings.RT_REFLECTION_HISTORY, "fish.rt.reflectionHistory", true, "rt.reflection_history"),
    RT_FOLIAGE(PerformanceSettings.RT_FOLIAGE, "fish.rt.foliage", true, "rt.foliage"),
    RT_WIND(PerformanceSettings.RT_WIND, "fish.rt.wind", true, "rt.wind"),
    RT_CONTACT_SHADOWS(PerformanceSettings.RT_CONTACT_SHADOWS, "fish.rt.contactShadows", true, "rt.contact_shadows"),
    RT_FOLIAGE_AA(PerformanceSettings.RT_FOLIAGE_AA, "fish.rt.foliageAA", true, "rt.foliage_aa"),
    RT_SPATIAL_LIGHTS(PerformanceSettings.RT_SPATIAL_LIGHTS, "fish.rt.spatialLights", true, "rt.spatial_lights"),
    RT_PROBES(PerformanceSettings.RT_PROBES, "fish.rt.probes", true, "rt.probes"),
    RT_SECOND_BOUNCE(PerformanceSettings.RT_SECOND_BOUNCE, "fish.rt.secondBounce", true, "rt.second_bounce"),
    RT_SKY_TRANSPORT(PerformanceSettings.RT_SKY_TRANSPORT, "fish.rt.skyTransport", true, "rt.sky_transport"),
    RT_NEAR_PROBES(PerformanceSettings.RT_NEAR_PROBES, "fish.rt.nearProbes", true, "rt.near_probes"),
    RT_NEAR_AO(PerformanceSettings.RT_NEAR_AO, "fish.rt.nearAO", true, "rt.near_ao"),
    RT_THIRD_BOUNCE(PerformanceSettings.RT_THIRD_BOUNCE, "fish.rt.thirdBounce", true, "rt.third_bounce"),
    RT_DEEP_BOUNCE(PerformanceSettings.RT_DEEP_BOUNCE, "fish.rt.deepBounce", true, "rt.deep_bounce"),
    RT_SPLIT_DENOISE(PerformanceSettings.RT_SPLIT_DENOISE, "fish.rt.splitDenoise", true, "rt.split_denoise"),
    RT_FAST_PROBES(PerformanceSettings.RT_FAST_PROBES, "fish.rt.fastProbes", true, "rt.fast_probes"),
    RT_SUBCELL_PROBES(PerformanceSettings.RT_SUBCELL_PROBES, "fish.rt.subcellProbes", true, "rt.subcell_probes"),
    RT_ADAPTIVE_PROBES(PerformanceSettings.RT_ADAPTIVE_PROBES, "fish.rt.adaptiveProbes", true, "rt.adaptive_probes"),
    RT_EXPOSURE_RAMP(PerformanceSettings.RT_EXPOSURE_RAMP, "fish.rt.exposureRamp", true, "rt.exposure_ramp"),
    RT_HIGHLIGHT_COMPRESSION(PerformanceSettings.RT_HIGHLIGHT_COMPRESSION, "fish.rt.highlightCompression", true, "rt.highlight_compression"),
    RT_RESERVOIRS(PerformanceSettings.RT_RESERVOIRS, "fish.rt.reservoirs", true, "rt.reservoirs");

    private static final String RT_MODE_PROPERTY = "fish.rt.mode";
    private static final String RT_SCALE_PROPERTY = "fish.rt.renderScale";
    private static final String RT_MODE_OVERRIDE = System.getProperty(RT_MODE_PROPERTY);
    private static final String RT_SCALE_OVERRIDE = System.getProperty(RT_SCALE_PROPERTY);
    private static final List<VideoOption> RT_OPTIONS = Arrays.stream(values()).filter(o -> o.rayTracing).toList();

    private final ConfigValue<Boolean> setting;
    private final String property;
    private final boolean rayTracing;
    private final String key;
    private final String override;

    VideoOption(ConfigValue<Boolean> setting, String property, boolean rayTracing, String key) {
        this.setting = setting;
        this.property = property;
        this.rayTracing = rayTracing;
        this.key = key;
        override = System.getProperty(property);
    }

    public static void initialize() {
        // Define every key before reading. Loader has already loaded its own renderer settings.
        boolean windows = RtxOption.WINDOWS;
        VIDEO.reload();
        for (var option : values()) option.setting.requiresRestart();
        PerformanceSettings.RT_MODE.requiresRestart();
        PerformanceSettings.RT_RENDER_SCALE.requiresRestart();
        RtxOption.freezeSettings();
        for (var option : List.of(BATCH, BUDGET)) {
            if (!option.locked() && option.requested()) System.setProperty(option.property, "true");
        }
        boolean vulkanRequested = net.xiaoyu233.fml.config.VideoOption.VULKAN.requested();
        String mode = rtModeRequested();
        if (!rtModeLocked() && vulkanRequested && !"off".equals(mode)) {
            System.setProperty(RT_MODE_PROPERTY, mode);
        }
        if (windows && vulkanRequested && "rtx".equals(mode)) RtxOption.publish();
        if (vulkanRequested && "cinematic".equals(mode)) {
            if (!rtScaleLocked()) {
                int scale = rtScaleRequested();
                if (scale != 100) {
                    System.setProperty(RT_SCALE_PROPERTY, String.format(Locale.ROOT, "%.2f", scale / 100.0f));
                }
            }
            for (VideoOption option : RT_OPTIONS) {
                if (!option.locked()) {
                    System.setProperty(option.property, Boolean.toString(option.setting.get()));
                }
            }
        }
    }

    public boolean locked() { return override != null; }

    public boolean isRayTracing() { return rayTracing; }

    public String key() { return key; }

    public static List<VideoOption> rayTracingOptions() { return RT_OPTIONS; }

    public boolean requested() {
        if (!locked()) return setting.get();
        return setting.defaultValue()
                ? !"false".equalsIgnoreCase(override.strip())
                : Boolean.parseBoolean(override.strip());
    }

    public boolean available(Set<VideoOption> draft, String rtMode, int rtScale) {
        return switch (this) {
            case RT_TEMPORAL_UPSCALE -> draft.contains(RT_TAA) && rtScale < 100;
            case RT_REFRACTION, RT_CAUSTICS -> draft.contains(RT_WATER_OPTICS);
            case RT_MATERIAL_MAPS, RT_ROUGH_REFLECTIONS, RT_REFLECTION_HISTORY -> draft.contains(RT_MATERIALS);
            case RT_WIND, RT_CONTACT_SHADOWS, RT_FOLIAGE_AA -> draft.contains(RT_FOLIAGE);
            case RT_PROBES, RT_RESERVOIRS -> draft.contains(RT_SPATIAL_LIGHTS);
            case RT_SECOND_BOUNCE -> draft.contains(RT_SPATIAL_LIGHTS) && draft.contains(RT_PROBES);
            case RT_NEAR_PROBES, RT_FAST_PROBES -> draft.contains(RT_SPATIAL_LIGHTS)
                    && draft.contains(RT_PROBES) && draft.contains(RT_SKY_TRANSPORT);
            case RT_NEAR_AO -> RT_NEAR_PROBES.available(draft, rtMode, rtScale) && draft.contains(RT_NEAR_PROBES);
            case RT_SUBCELL_PROBES -> RT_NEAR_AO.available(draft, rtMode, rtScale) && draft.contains(RT_NEAR_AO);
            case RT_ADAPTIVE_PROBES -> RT_SUBCELL_PROBES.available(draft, rtMode, rtScale) && draft.contains(RT_SUBCELL_PROBES);
            case RT_SPLIT_DENOISE -> draft.contains(RT_SKY_TRANSPORT) && draft.contains(RT_SPATIAL_LIGHTS);
            case RT_THIRD_BOUNCE -> draft.contains(RT_SKY_TRANSPORT) && draft.contains(RT_SPATIAL_LIGHTS)
                    && draft.contains(RT_PROBES) && draft.contains(RT_SECOND_BOUNCE);
            case RT_DEEP_BOUNCE -> RT_THIRD_BOUNCE.available(draft, rtMode, rtScale) && draft.contains(RT_THIRD_BOUNCE);
            default -> true;
        };
    }

    public static boolean rtModeLocked() { return RT_MODE_OVERRIDE != null; }

    public static String rtModeSaved() {
        return rtModeLocked() ? normalizeRtMode(RT_MODE_OVERRIDE) : normalizeRtMode(PerformanceSettings.RT_MODE.savedValue());
    }

    public static String rtModeDefault() {
        return rtModeLocked() ? rtModeSaved() : normalizeRtMode(PerformanceSettings.RT_MODE.defaultValue());
    }

    public static String rtModeRequested() {
        return rtModeLocked() ? normalizeRtMode(RT_MODE_OVERRIDE) : normalizeRtMode(PerformanceSettings.RT_MODE.get());
    }

    public static boolean rtScaleLocked() { return RT_SCALE_OVERRIDE != null; }

    public static int rtScaleSaved() {
        return rtScaleLocked() ? parseScalePercent(RT_SCALE_OVERRIDE) : PerformanceSettings.RT_RENDER_SCALE.savedValue();
    }

    public static int rtScaleDefault() {
        return rtScaleLocked() ? rtScaleSaved() : PerformanceSettings.RT_RENDER_SCALE.defaultValue();
    }

    public static int rtScaleRequested() {
        return rtScaleLocked() ? parseScalePercent(RT_SCALE_OVERRIDE) : PerformanceSettings.RT_RENDER_SCALE.get();
    }

    private static String normalizeRtMode(String mode) {
        return normalizeRtMode(mode, RtxOption.INSTALLED);
    }

    static String normalizeRtMode(String mode, boolean installed) {
        if (mode == null) return "off";
        String trimmed = mode.strip().toLowerCase(Locale.ROOT);
        return trimmed.isEmpty() || (!installed && "rtx".equals(trimmed)) ? "off" : trimmed;
    }

    private static int parseScalePercent(String value) {
        try {
            float parsed = Float.parseFloat(value.strip());
            if (parsed >= 0.5f && parsed <= 1.0f) return Math.round(parsed * 100.0f);
        } catch (RuntimeException ignored) {}
        return 100;
    }

    public static EnumSet<VideoOption> saved() {
        return selection(false);
    }

    public static EnumSet<VideoOption> defaults() {
        return selection(true);
    }

    private static EnumSet<VideoOption> selection(boolean defaults) {
        var result = EnumSet.noneOf(VideoOption.class);
        for (VideoOption option : values()) {
            boolean enabled = defaults ? option.setting.defaultValue() : option.setting.savedValue();
            if (option.locked() ? option.requested() : enabled) result.add(option);
        }
        return result;
    }

    static void collect(Set<VideoOption> enabled, String rtMode, int rtScale,
                        java.util.Map<RtxOption,String> rtx, VideoSettingsRegistry.Edits edits) {
        if (RtxOption.INSTALLED && rtx != null) RtxOption.edits(rtx,edits);
        for (VideoOption option : values()) {
            if (!option.locked() && enabled.contains(option) != option.setting.savedValue())
                edits.set(option.setting, enabled.contains(option));
        }
        String normalizedMode = normalizeRtMode(rtMode);
        if (!rtModeLocked() && !normalizedMode.equals(normalizeRtMode(PerformanceSettings.RT_MODE.savedValue())))
            edits.set(PerformanceSettings.RT_MODE, normalizedMode);
        int clampedScale = Math.clamp(rtScale, 50, 100);
        if (!rtScaleLocked() && clampedScale != PerformanceSettings.RT_RENDER_SCALE.savedValue())
            edits.set(PerformanceSettings.RT_RENDER_SCALE, clampedScale);
    }
}

package com.pixulse.video;

import net.xiaoyu233.fml.config.ConfigValue;
import net.xiaoyu233.fml.config.ValueCodec;
import static org.moddedmite.fishloader.config.VideoSettings.VIDEO;

final class PerformanceSettings {
    static final ConfigValue<Boolean> BUDGET = option("terrainBudget", false);
    static final ConfigValue<String> RT_MODE = VIDEO.define("rtMode", "off", ValueCodec.STRING);
    static final ConfigValue<Integer> RT_RENDER_SCALE = VIDEO.define("rtRenderScale", 100, ValueCodec.intRange(50, 100));
    static final ConfigValue<Boolean> RT_TAA = option("rtTaa", false);
    static final ConfigValue<Boolean> RT_TEMPORAL_UPSCALE = option("rtTemporalUpscale", false);
    static final ConfigValue<Boolean> RT_SUN_SHAFTS = option("rtSunShafts", true);
    static final ConfigValue<Boolean> RT_WATER_OPTICS = option("rtWaterOptics", true);
    static final ConfigValue<Boolean> RT_REFRACTION = option("rtRefraction", true);
    static final ConfigValue<Boolean> RT_CAUSTICS = option("rtCaustics", true);
    static final ConfigValue<Boolean> RT_MATERIALS = option("rtMaterials", true);
    static final ConfigValue<Boolean> RT_MATERIAL_MAPS = option("rtMaterialMaps", true);
    static final ConfigValue<Boolean> RT_ROUGH_REFLECTIONS = option("rtRoughReflections", false);
    static final ConfigValue<Boolean> RT_REFLECTION_HISTORY = option("rtReflectionHistory", true);
    static final ConfigValue<Boolean> RT_FOLIAGE = option("rtFoliage", true);
    static final ConfigValue<Boolean> RT_WIND = option("rtWind", true);
    static final ConfigValue<Boolean> RT_CONTACT_SHADOWS = option("rtContactShadows", true);
    static final ConfigValue<Boolean> RT_FOLIAGE_AA = option("rtFoliageAa", true);
    static final ConfigValue<Boolean> RT_SPATIAL_LIGHTS = option("rtSpatialLights", true);
    static final ConfigValue<Boolean> RT_PROBES = option("rtProbes", true);
    static final ConfigValue<Boolean> RT_SECOND_BOUNCE = option("rtSecondBounce", true);
    static final ConfigValue<Boolean> RT_SKY_TRANSPORT = option("rtSkyTransport", false);
    static final ConfigValue<Boolean> RT_NEAR_PROBES = option("rtNearProbes", false);
    static final ConfigValue<Boolean> RT_NEAR_AO = option("rtNearAo", false);
    static final ConfigValue<Boolean> RT_THIRD_BOUNCE = option("rtThirdBounce", false);
    static final ConfigValue<Boolean> RT_DEEP_BOUNCE = option("rtDeepBounce", false);
    static final ConfigValue<Boolean> RT_SPLIT_DENOISE = option("rtSplitDenoise", false);
    static final ConfigValue<Boolean> RT_FAST_PROBES = option("rtFastProbes", false);
    static final ConfigValue<Boolean> RT_SUBCELL_PROBES = option("rtSubcellProbes", false);
    static final ConfigValue<Boolean> RT_ADAPTIVE_PROBES = option("rtAdaptiveProbes", false);
    static final ConfigValue<Boolean> RT_EXPOSURE_RAMP = option("rtExposureRamp", true);
    static final ConfigValue<Boolean> RT_HIGHLIGHT_COMPRESSION = option("rtHighlightCompression", true);
    static final ConfigValue<Boolean> RT_RESERVOIRS = option("rtReservoirs", false);

    private static ConfigValue<Boolean> option(String key, boolean initial) {
        return VIDEO.define(key, initial, ValueCodec.BOOLEAN);
    }
}

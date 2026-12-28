package com.pixulse.video;

import java.util.*;
import java.util.function.*;
import net.xiaoyu233.fml.config.VideoSettingsRegistry;
import net.xiaoyu233.fml.config.VideoSettingsRegistry.*;
import org.lwjglx.opengl.Display;
import static com.pixulse.video.VideoOption.BATCH;
import static com.pixulse.video.VideoOption.BUDGET;

/** One draft per Highway menu. Initialization runs before selecting ray and terrain mixins. */
public final class PerformancePanel implements Panel {
    private static final String[] RT_MODES = RtxOption.INSTALLED
            ? new String[]{"off", "voxel", "water", "gi", "quality", "cinematic", "rtx"}
            : new String[]{"off", "voxel", "water", "gi", "quality", "cinematic"};
    private static final int[] RT_SCALES = {50, 67, 75, 85, 100};
    private EnumSet<VideoOption> draft = VideoOption.saved();
    private Map<RtxOption,String> rtxDraft = RtxOption.selection(false);
    private RtxProfile lastProfile;
    private String rtxMemory = "...";
    private String rtMode = VideoOption.rtModeSaved();
    private int rtScale = VideoOption.rtScaleSaved();
    private Controls ui;
    private long memorySample;

    public static void install() {
        VideoOption.initialize();
        VideoSettingsRegistry.register("fish_client_performance", PerformancePanel::new);
    }

    private String tr(String key) { return ui.translate("fish.video." + key); }

    @Override public void engine(Controls ui, boolean vulkan) {
        this.ui = ui;
        toggle(BATCH, vulkan && batchAvailable());
        toggle(BUDGET, vulkan);
    }

    private void toggle(VideoOption option, boolean enabled) {
        ui.toggle(tr(option.key()), tr(option.locked() ? "tip.locked" : "tip." + option.key()),
                draft.contains(option), enabled && !option.locked(), on -> {
                    if (on) draft.add(option);
                    else draft.remove(option);
                });
    }

    @Override public void sections(Controls ui, boolean rtVulkan) {
        this.ui = ui;
        ui.section(tr("section.raytracing"));
        String tip = VideoOption.rtModeLocked() ? tr("tip.locked")
                : !rtVulkan ? tr("tip.rt.requires_vulkan")
                : "rtx".equals(rtMode) ? tr("tip.rt.rtx") : tr("tip.rt.mode");
        ui.button(tr("rt.mode") + ": " + formatRtMode(rtMode), tip, true,
                !VideoOption.rtModeLocked() && rtVulkan, this::cycleRtMode);
        if (rtVulkan && "cinematic".equalsIgnoreCase(rtMode)) {
            ui.button(tr("rt.render_scale") + ": " + rtScale + "%",
                    tr(VideoOption.rtScaleLocked() ? "tip.locked" : "tip.rt.render_scale"),
                    true, !VideoOption.rtScaleLocked(), this::cycleRtScale);
            for (var option : VideoOption.rayTracingOptions())
                toggle(option, option.available(draft, rtMode, rtScale));
        }
        if (rtVulkan && RtxOption.INSTALLED && "rtx".equalsIgnoreCase(rtMode)) addRtxOptions();
    }

    private void addRtxOptions() {
        var profile = RtxProfile.match(rtxDraft);
        ui.button(tr("rtx.profile") + ": " + (profile == null ? tr("custom") : tr("rtx." + profile.key)),
                tr("rtx.profile.tip"), true, true, this::cycleProfile);
        String section = "";
        for (var option : RtxOption.values()) {
            if (!section.equals(option.group())) {
                section = option.group();
                ui.section(tr("rtx." + section));
            }
            String value = rtxDraft.get(option);
            value = switch (value) {
                case "false", "off" -> ui.translate("options.off");
                case "true" -> ui.translate("options.on");
                case "quality", "balanced", "performance", "photo", "extreme" -> tr("rtx." + value);
                case "dlaa" -> "DLAA";
                default -> value;
            };
            if (option == RtxOption.GRADE && !option.locked())
                value = tr(Boolean.parseBoolean(rtxDraft.get(option)) ? "rtx.film" : "rtx.natural");
            String label = tr("rtx." + option.key()) + ": " + value;
            String hint = option.locked() ? tr("tip.locked") : tr("rtx." + section + ".tip");
            ui.button(label, label + " (fish.rtx." + option.key() + ") " + hint,
                    false, option.available(rtxDraft), reverse -> {
                        lastProfile = null;
                        rtxDraft.put(option, option.cycle(rtxDraft.get(option), reverse));
                    });
        }
    }

    private void cycleProfile(boolean reverse) {
        var profile = RtxProfile.match(rtxDraft);
        if (profile == null) profile = lastProfile;
        var profiles = RtxProfile.values();
        int step = reverse ? -1 : 1;
        int index = profile == null ? (step > 0 ? 0 : profiles.length - 1)
                : Math.floorMod(profile.ordinal() + step, profiles.length);
        lastProfile = profiles[index];
        lastProfile.apply(rtxDraft);
    }

    @Override public void diagnostics(BiConsumer<String, Supplier<String>> rows) {
        rows.accept(tr("rt.mode"), () -> formatRtMode(Display.isVulkan() ? VideoOption.rtModeRequested() : "off"));
        if (!RtxOption.INSTALLED || !Display.isVulkan() || !"rtx".equals(VideoOption.rtModeRequested())) return;
        rows.accept(tr("rtx.backend"), () -> {
            String state = Display.rtxStatus();
            return state.isEmpty() ? tr("rtx.inactive") : state;
        });
        rows.accept(tr("rtx.alloc"), () -> {
            long now = System.nanoTime();
            if (memorySample == 0 || now - memorySample >= 500_000_000L) {
                rtxMemory = Display.rtxMemory();
                memorySample = now;
            }
            return rtxMemory;
        });
        rows.accept(tr("rtx.queue"), Display::rtxQueue);
    }

    @Override public boolean changed() {
        return RtxOption.INSTALLED && RtxOption.changed(rtxDraft, false)
                || !draft.equals(VideoOption.saved()) || !rtMode.equals(VideoOption.rtModeSaved())
                || rtScale != VideoOption.rtScaleSaved();
    }

    @Override public boolean restartRequired() {
        String requestedMode = VideoOption.rtModeRequested();
        boolean cinematicActive = "cinematic".equalsIgnoreCase(requestedMode) || "cinematic".equalsIgnoreCase(rtMode);
        boolean restart = (RtxOption.INSTALLED && RtxOption.changed(rtxDraft,true)) || !rtMode.equals(requestedMode) || (cinematicActive && rtScale != VideoOption.rtScaleRequested());
        for (VideoOption option : VideoOption.values()) {
            if (option.isRayTracing() && !cinematicActive) continue;
            restart |= option.requested() != draft.contains(option);
        }
        return restart;
    }

    @Override public void reset() {
        draft = VideoOption.defaults();
        lastProfile = null;
        rtxDraft = RtxOption.selection(true);
        rtMode = VideoOption.rtModeDefault();
        rtScale = VideoOption.rtScaleDefault();
    }

    private static boolean batchAvailable() {
        return !Display.isVulkan() || Display.terrainBatchAvailable();
    }

    @Override public void preset(Preset preset) {
        if (!BATCH.locked()) {
            if (preset != Preset.COMPATIBLE && batchAvailable()) draft.add(BATCH);
            else draft.remove(BATCH);
        }
        if (BUDGET.locked()) return;
        if (preset == Preset.PERFORMANCE) draft.add(BUDGET);
        else draft.remove(BUDGET);
    }

    @Override public boolean matches(Preset preset) {
        return (BATCH.locked() || draft.contains(BATCH) == (preset != Preset.COMPATIBLE && batchAvailable()))
                && (BUDGET.locked() || draft.contains(BUDGET) == (preset == Preset.PERFORMANCE));
    }

    @Override public void collect(Edits edits) {
        VideoOption.collect(draft, rtMode, rtScale, rtxDraft, edits);
    }

    private String formatRtMode(String mode) {
        return switch (mode.toLowerCase(Locale.ROOT)) {
            case "off" -> ui.translate("options.off");
            case "voxel" -> tr("rt.mode.voxel");
            case "water" -> tr("rt.mode.water");
            case "gi" -> tr("rt.mode.gi");
            case "quality" -> tr("rt.mode.quality");
            case "cinematic" -> tr("rt.mode.cinematic");
            case "rtx" -> tr("rt.mode.rtx");
            default -> mode;
        };
    }

    private void cycleRtMode(boolean reverse) {
        int cur = -1;
        for (int i = 0; i < RT_MODES.length; i++) {
            if (RT_MODES[i].equalsIgnoreCase(rtMode)) {
                cur = i;
                break;
            }
        }
        int next;
        if (cur < 0) next = 0;
        else if (reverse) next = (cur + RT_MODES.length - 1) % RT_MODES.length;
        else next = (cur + 1) % RT_MODES.length;
        rtMode = RT_MODES[next];
    }

    private void cycleRtScale(boolean reverse) {
        int cur = RT_SCALES.length - 1;
        int bestDiff = Integer.MAX_VALUE;
        for (int i = 0; i < RT_SCALES.length; i++) {
            int diff = Math.abs(RT_SCALES[i] - rtScale);
            if (diff < bestDiff) {
                bestDiff = diff;
                cur = i;
            }
        }
        int next = reverse
                ? (cur + RT_SCALES.length - 1) % RT_SCALES.length
                : (cur + 1) % RT_SCALES.length;
        rtScale = RT_SCALES[next];
    }
}

package com.pixulse.raytracing;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class RayPlugin implements IMixinConfigPlugin {
    private boolean enabled;

    @Override public void onLoad(String pkg) {
        // Earlier 4.1.2 builds own these settings and have no panel API.
        if (hasVideoRegistry()) com.pixulse.video.PerformancePanel.install();
        String renderer = System.getProperty("fish.renderer", "opengl").strip();
        boolean vulkan = "vulkan".equalsIgnoreCase(renderer) || "auto".equalsIgnoreCase(renderer);
        String mode = System.getProperty("fish.rt.mode", "off").strip().toLowerCase(java.util.Locale.ROOT);
        enabled = vulkan && switch (mode) {
            case "debug", "grid", "voxel", "auto", "lighting", "quality", "cinematic",
                 "rtx", "native", "native-water", "native-gi", "compute", "water", "gi" -> true;
            default -> false;
        };
        org.lwjglx.graphics.LightingProgram.register(new com.pixulse.raytracing.vulkan.RayProgram(enabled ? mode : "off"));
    }

    private static boolean hasVideoRegistry() {
        try {
            Class.forName("net.xiaoyu233.fml.config.VideoSettingsRegistry", false, RayPlugin.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException legacyLoader) {
            return false;
        }
    }

    @Override public boolean shouldApplyMixin(String target, String mixin) { return enabled; }
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> own, Set<String> other) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}

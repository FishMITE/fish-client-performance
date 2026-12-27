package smoke;

import net.xiaoyu233.fml.relaunch.Bootstrap;
import net.xiaoyu233.fml.relaunch.Launch;
import org.spongepowered.asm.mixin.Mixins;
import org.lwjglx.graphics.LightingProgram;

public final class PerformanceProbe {
    public static void main(String[] args) throws Exception {
        Bootstrap.launch("smoke.PerformanceProbe$Target", args, args[0].equals("server"));
    }

    public static final class Target {
        public static void main(String[] args) throws Exception {
            Mixins.registerErrorHandlerClass(LoaderProbe.StrictMixins.class.getName());
            verify("LongHashMap", "performance.mixin.FixLongHashMap");
            verify("World", "performance.mixin.FixLongHashMapWorld");
            if ("client".equals(args[0])) {
                verify("Minecraft", "performance.mixin.FpsUnlimited");
                verify("EntityRenderer", "performance.mixin.FpsUnlimit2");
                verify("GuiMainMenu", "performance.mixin.PanoramaMixin");
                boolean applied = Mixins.getMixinsForClass("net.minecraft.EntityRenderer").stream()
                        .anyMatch(info -> info.getClassName().equals("com.pixulse.terrain.mixin.TerrainLoopMixin"));
                if (applied != Boolean.parseBoolean(args[1])) throw new AssertionError("Terrain enabled: " + applied);
                boolean rays = Boolean.parseBoolean(args[2]);
                for (String type : java.util.List.of("EntityRenderer", "ChunkProviderClient", "Chunk", "Minecraft",
                        "WorldRenderer", "RenderGlobal", "Render", "ItemRenderer")) {
                    String target = "net.minecraft." + type;
                    Class.forName(target, false, Launch.knotLoader.getClassLoader()).getDeclaredMethods();
                    boolean found = Mixins.getMixinsForClass(target).stream().anyMatch(info ->
                            info.getClassName().equals("com.pixulse.raytracing.game.mixin." + type + "Mixin"));
                    if (found != rays) throw new AssertionError(type + " ray tracing: " + found);
                }
                if (!LightingProgram.installed()) throw new AssertionError("Lighting controls missing");
                if (rays) {
                    var provider = LightingProgram.provider();
                    if ("rtx".equals(provider.mode())) {
                        var actors = provider.newGeometry();
                        actors.scope(1, 1, 0);
                        if (!actors.capturing()) throw new AssertionError("Missing actor capture");
                        actors.clear();
                        var sdk = provider.newReconstruction();
                        if (sdk.frames()) throw new AssertionError("SDK active before device creation");
                        sdk.shutdown();
                        for (String name : new String[]{"RtxPathTracer", "NativeSun", "RayStructures", "KhrRayScene", "MetalRayScene"}) {
                            var backend = Class.forName("com.pixulse.raytracing.vulkan." + name,
                                    false, Launch.knotLoader.getClassLoader());
                            backend.getDeclaredMethods();
                            if (backend.getClassLoader() != provider.getClass().getClassLoader())
                                throw new AssertionError(name + " bypassed the mod loader");
                        }
                    }
                    try (var scene = provider.newScene()) {
                        var snapshot = scene.snapshot(0, 0, 0);
                        provider.newBudget().select(snapshot, xyz -> false, 1024, false);
                    }
                    for (var variant : LightingProgram.Variant.values()) {
                        if (variant == LightingProgram.Variant.BASE) continue;
                        for (boolean cinematic : new boolean[]{true, false}) {
                            String name = provider.fragment(variant, cinematic, cinematic, cinematic, cinematic, cinematic);
                            try (var stream = LightingProgram.open(name)) {
                                if (stream == null) throw new AssertionError(name);
                            }
                        }
                    }
                }
                try (var shader = LightingProgram.open("rtx.comp.spv")) {
                    if ((shader != null) != rays) throw new AssertionError("Shader registration");
                }
            }
            System.out.println("Performance probe passed");
        }

        private static void verify(String target, String mixin) throws Exception {
            String name = "net.minecraft." + target;
            Class.forName(name, false, Launch.knotLoader.getClassLoader()).getDeclaredMethods();
            if (Mixins.getMixinsForClass(name).stream().noneMatch(info ->
                    info.getClassName().equals("com.pixulse." + mixin))) throw new AssertionError(mixin);
        }
    }
}

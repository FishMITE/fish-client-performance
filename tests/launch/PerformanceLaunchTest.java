package org.moddedmite.fishloader;

import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PerformanceLaunchTest {
    @org.junit.jupiter.api.Test
    void savedVideoSettings(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        var file = dir.resolve("config/fish-video.json");
        java.nio.file.Files.createDirectories(file.getParent());
        java.nio.file.Files.writeString(file, """
                {"terrainBudget":true,"rtMode":"cinematic","rtRenderScale":75,"rtTaa":true,"other":42}
                """);
        for (boolean budget : new boolean[]{true, false}) {
            GameProcess.run(dir, GameProcess.classpath("client"), Map.of("minecraft.path", GameFixture.GAME,
                    "fabric.addMods", System.getProperty("performance.jar"), "fish.renderer", "auto",
                    "probe.video", true), "smoke.PerformanceProbe", "client", Boolean.toString(budget), "true")
                    .expect("Performance probe passed");
        }
        org.junit.jupiter.api.Assertions.assertTrue(java.nio.file.Files.readString(file).contains("other"));
    }

    @org.junit.jupiter.api.Test
    void developmentClient(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        GameProcess.run(dir, GameProcess.classpath("client"), Map.of("minecraft.path", GameFixture.GAME,
                "fabric.addMods", System.getProperty("performance.jar"), "fabric.development", true,
                "fish.runtimeNamespace", "intermediary"), "smoke.PerformanceProbe", "client", "false", "false")
                .expect("Performance probe passed");
    }

    @ParameterizedTest
    @CsvSource({"client,vulkan,true,voxel,true", "client,auto,true,auto,true",
            "client,opengl,true,rtx,false", "client,vulkan,false,off,false", "server,opengl,false,off,false",
            "client,vulkan,false,unknown,false", "client,vulkan,true,cinematic,true",
            "client,vulkan,false,rtx,true", "client,vulkan,false,native-gi,true",
            "client,vulkan,false,native,true",
            "client,vulkan,false,native-water,true",
            "client,vulkan,false,lighting,true",
            "client,vulkan,false,gi,true",
            "client,vulkan,false,grid,true",
            "client,vulkan,false,quality,true",
            "client,vulkan,false,water,true",
            "client,vulkan,false,compute,true",
            "client,vulkan,false,debug,true"})
    void externalMixins(String side, String renderer, boolean budget, String mode, boolean rays) throws Exception {
        GameProcess.run(GameFixture.BUILD.resolve("smoke/performance").resolve(side),
                GameProcess.classpath(side), Map.of("minecraft.path", GameFixture.GAME,
                        "fabric.addMods", System.getProperty("performance.jar"),
                        "fish.renderer", renderer, "fish.rt.mode", mode, "fish.vulkan.terrainBudget", budget,
                        "mixin.debug.countInjections", true), "smoke.PerformanceProbe", side, Boolean.toString(budget && !renderer.equals("opengl")),
                        Boolean.toString(rays))
                .expect("Performance probe passed");
    }
}

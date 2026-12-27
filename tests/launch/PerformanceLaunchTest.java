package org.moddedmite.fishloader;

import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PerformanceLaunchTest {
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

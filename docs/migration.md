# Migration baseline

FishLoader 8028d20cfa080e19d6e7931270d63c0c19361f25 and fish-client-performance 1da337e, MITE R196, JDK 25. Before removal, FishLoader passed `bash gradlew test` (82 tasks, 77 up to date). Neither extracted module had its own unit tests. No frame-time baseline was captured.

| Original FishLoader path | Owner after the split |
| --- | --- |
| builtins/fish-performance | com.pixulse.performance, three mixins. Highway owns both FPS mixins |
| builtins/fish-terrain | com.pixulse.terrain, one mixin and TerrainBudget |
| tests/probes/resources/.../mixins.tsv | Highway verifies both FPS mixins. PerformanceProbe checks them alongside the external mixins |
| src/lwjgl3/java/org/lwjglx | Loader retains SDL, rendering lifecycle and shared backends |

## Launch checks

Build the mod first. In a sibling FishLoader checkout with the R196 game fixture, run

```sh
bash gradlew test smokeLwjgl3 launchTest --tests '*MixinTest.appliesBuiltinMixins'
bash gradlew -I ../fish-client-performance/tests/integration.gradle \
  -PperformanceJar=../fish-client-performance/build/libs/fish-client-performance-0.1.000.jar \
  launchTest --tests '*PerformanceLaunchTest'
```

The second command adds test sources only for this invocation. It loads transformed classes on both sides without creating a GPU device or starting a world.

## Video settings

Use matching builds of Highway and this mod. Both old and new Loader builds report 4.1.2. Earlier builds lack the FPS mixins now supplied by Highway. Refresh the local Loader repository before compiling the mod.

Highway owns the frame limit, renderer, terrain batching and Metal controls. During client mixin initialization, RayPlugin installs PerformancePanel through VideoSettingsRegistry. The panel defines the update budget, ray tracing and RTX keys in fish-video.json and publishes launch properties before mixin selection. Explicit JVM overrides lock their respective controls.

VideoSettingsRegistry.register takes a unique ID and a panel factory. Highway opens fresh drafts per screen and rebuilds the visible controls on each click. The engine slot accepts paired controls. A single remaining control spans the row. The sections slot supplies independent headings, buttons, choices and sliders. Collect edits via Edits.set so all panels and the frame limit save in one transaction. Removing a mod leaves its stored keys intact.

## Extension lifecycle

Call Display.registerRenderExtension with a factory before Display.create on the render thread. Each backend attempt prepares a fresh extension before window creation. Ready follows renderer creation. Resize reports framebuffer pixels. Both display update paths bracket presentation. Chunk release invalidates world resources. Close runs in reverse order before renderer destruction, including failed startup and AUTO fallback.

## Ray tracing

The external client plugin registers the lighting provider before Vulkan initialization. It supplies the shader resources, shader variants, scene and budget factories, tracing parameters and a Vulkan post-processing pass. Graphics resources are valid only for the current swapchain. The server never registers a provider. Disabled modes and OpenGL skip ray mixins.

The original 25 Java sources and 51 shader files came from builtins/fish-raytracing. The mod builds 52 SPIR-V variants using two additional legacy shader templates. Keep the vertex layout synchronized with the renderer. The two scene unit tests and five graphics probe sources now live here. Run `./gradlew checkRtxScene` for CPU and SPIR-V checks or `./gradlew probeTerrainLighting -Dfish.rt.mode=voxel` on a Vulkan workstation.

The mod owns dynamic geometry capture, the path tracer, reconstruction, native sunlight dispatch and the KHR and Metal acceleration structures. Loader owns device selection, frame synchronization, shared render targets and water drawing. The existing fish-highway VideoScreen and fish-video.json remain the single configuration path. The mod provides translations.

On macOS, `./gradlew probeTerrainLighting -Dfish.rt.mode=native-gi` builds MetalRays.m and checks native output. For a separate Loader run, pass `-Dfish.rt.metalLibrary=/absolute/path/to/build/ray-probe/libMetalRays.dylib` after running `./gradlew compileMetalRays` here.

## Native packages and benchmarks

The mod builds the [Windows runtime](../src/main/native/rtx/README.md) and publishes the ZIP with the `rtx-windows-x64` classifier. Loader no longer ships this archive or advertises its old download coordinates. The historical H13 archive in `docs/ray-tracing` uses Git LFS.

Use a Highway-compatible R196 overworld save with a living player. The driver copies it into the Loader build directory. With sibling checkouts and a built mod, run from fish-client-performance

```sh
python3 tools/benchmark_renderers.py --save /absolute/path/to/save --route static --runs 1 --frames 100
```

Set `FISH_LOADER_DIR` for a non-sibling checkout. The driver loads `tests/benchmark.gradle` only for benchmark invocations. Startup and Highway benchmarks remain in Loader. For individual runs from FishLoader

```sh
bash gradlew -I ../fish-client-performance/tests/benchmark.gradle \
  -PperformanceJar=../fish-client-performance/build/libs/fish-client-performance-0.1.000.jar \
  benchmarkVulkanTerrain -PworldFixture=/absolute/path/to/save -PprofileWorld=capped
```

Use `tools/terrain_report.py` on the archived directories in Loader's `build/reports/vulkan`. The lighting and grove reports require matching sequence captures. See `tools/lighting_report.py --help` and `tools/grove_report.py --help`.

## Release boundary

FishLoader publishes its main artifact, LWJGL bridge, both source archives and POM. Highway retains video configuration. The installer handles the base game and Loader only. It leaves existing custom JVM arguments and optional files alone.

The mod build writes `build/libs/performance-runtime.json` for independent verification of the remapped JAR, Windows archive and DLL. The JAR also contains the DLL digest used before native loading. See [Windows setup](RTX.md). Windows hardware validation remains outstanding.

# Fish Client Performance

MITE R196 performance improvements for FishLoader. The common mixins change chunk hash lookup. Client mixins handle FPS limits and panorama texture reuse.

Build the split FishLoader checkout first with JDK 25 and `bash gradlew lwjgl3Jar`. Then run `./gradlew build` here. The default bridge is `../FishLoader/build/libs/fishloader-4.1.2-lwjgl3.jar`. Override it with `-PfishBridge=/path/to/bridge.jar`.

Install `build/libs/fish-client-performance-0.1.000.jar` with the split FishLoader 4.1.2 build. Older distributions containing fish-performance or fish-terrain conflict with the mod. The published 4.1.0 dependency is for compilation only. Until a split loader is published, use the [local integration test](docs/migration.md) instead of the default runClient task.

Terrain scheduling is opt-in. Set `-Dfish.renderer=vulkan -Dfish.vulkan.terrainBudget=true`. Auto mode also works when it selects Vulkan. OpenGL fallback bypasses scheduling.

Ray tracing defaults to off. Use `-Dfish.renderer=vulkan -Dfish.rt.mode=voxel` to enable voxel shadows. See [Windows RTX](docs/RTX.md) for the optional native backend.

## License

Original project files retain the [MIT license](LICENSE). Performance, terrain, shaders, graphics tests and ray tracing code imported from FishLoader is marked [GPL-3.0-only](LICENSES/GPL-3.0-only.txt). See [migration notes](docs/migration.md) for provenance.

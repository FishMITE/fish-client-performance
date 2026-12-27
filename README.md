# Fish Client Performance

Client performance mod for MITE using FishLoader and Fish Loom.

## Build and run

Install **JDK 25** and run these commands from the project root. The first build requires an internet connection. On Windows, use `gradlew.bat` in place of `./gradlew`.

```sh
./gradlew build
./gradlew runClient
```

The default build targets **MITE R196** with MCP mappings and produces `build/libs/fish-client-performance-0.1.000.jar`.

To target **MITE R195**, change both settings in `gradle.properties` and reload Gradle.

```properties
minecraft_version=195
mcp_mappings=195+build.1
```

## License

[MIT](LICENSE)

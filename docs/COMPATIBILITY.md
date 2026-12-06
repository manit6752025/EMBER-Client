# Minecraft compatibility plan

EMBER's shared Java core is deliberately independent of Minecraft classes. Each Fabric adapter owns all game-version-specific integration.

| Target | Status | Java toolchain | Release policy |
|---|---|---:|---|
| Java 1.21.8 | Initial baseline | 21 | Build and launch-test before release |
| Java 1.21.9–1.21.x | Planned adapters | Verify per target | Separate artifact per target |
| Java 26.1 | Planned adapter | 25-series toolchain expected; verify exact Fabric setup | Separate artifact |
| Java 26.2 | Planned adapter | Verify per target | Separate artifact |
| Java 26.3 | Requested target; unverified | Verify per target | Do not claim support until CI and launch test pass |

Do not infer compatibility from a shared major/minor label. For every target, record the exact Minecraft version, Fabric Loader, Fabric API, mappings, Loom version and required JDK.

The common module is compiled independently. Fabric adapters may be added as separate Gradle subprojects after their toolchain coordinates are checked against the official Fabric documentation and metadata.

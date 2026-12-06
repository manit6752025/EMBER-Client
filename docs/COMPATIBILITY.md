# Minecraft compatibility plan

EMBER's shared Java core is deliberately independent of Minecraft classes. Each Fabric adapter owns all game-version-specific integration.

| Target | Status | Java toolchain | Fabric baseline |
|---|---|---:|---|
| Java 1.21.8 | Adapter scaffold committed; build/launch verification pending | 21 | Loader 0.16.14, Fabric API 0.136.1+1.21.8, Yarn 1.21.8+build.1, Loom 1.19.7 |
| Java 1.21.9–1.21.x | Planned adapters | Verify per target | Resolve exact versions per target |
| Java 26.1 | Planned adapter | Verify official toolchain | Uses non-obfuscated Loom plugin family |
| Java 26.2 | Planned adapter | Verify official toolchain | Uses non-obfuscated Loom plugin family |
| Java 26.3 | Requested target; unverified | Verify official toolchain | Uses non-obfuscated Loom plugin family |

The 1.21.8 game and mod bytecode target JDK 21. The current Loom 1.19.7 build plugin itself requires a JDK 25 Gradle runtime, so CI installs both JDK 21 (compiler toolchain) and JDK 25 (Gradle runtime). The repository uses the current Loom remap plugin family for obfuscated game versions and pins the selected API/mappings coordinates in the adapter build.

Do not infer compatibility from a shared major/minor label. For every target, record the exact Minecraft version, Fabric Loader, Fabric API, mappings, Loom version and required JDK.

Minecraft 26.1 and newer use the non-obfuscated game distribution and the `net.fabricmc.fabric-loom` plugin ID. Minecraft 1.21.11 and older use `net.fabricmc.fabric-loom-remap`. Keep these as separate adapters because mappings and build conventions differ.

The 1.21.8 adapter currently contains the Fabric entrypoint, a basic in-game ClickGUI, an FPS/coordinates HUD and a right-Shift hotkey. These are initial implementation details, not a verified release: the Gradle build and an actual client launch must pass before 1.21.8 is advertised as supported.

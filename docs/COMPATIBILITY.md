# Minecraft compatibility plan

EMBER's shared Java core is deliberately independent of Minecraft classes. Each Fabric adapter owns game-version-specific integration.

| Target | Status | Java toolchain | Fabric baseline |
|---|---|---:|---|
| Java 1.21.8 | Full initial client slice; CI build verified, launch test pending | 21 | Loader 0.16.14, Fabric API 0.136.1+1.21.8, Yarn 1.21.8+build.1, Loom 1.19.7 |
| Java 1.21.9 | Adapter port added; input API migration applied, CI recheck pending | 21 | Loader 0.17.2, Fabric API 0.134.1+1.21.9, Yarn 1.21.9+build.1, Loom 1.19.7 |
| Java 1.21.10 | Full 1.21.8 feature source ported; input API migration applied, CI recheck pending | 21 | Loader 0.19.5, Fabric API 0.138.4+1.21.10, Yarn 1.21.10+build.3, Loom 1.19.7 |\n| Java 1.21.11 | Full 1.21.8 feature source ported; input API migration applied, CI recheck pending | 21 | Loader 0.19.5, Fabric API 0.141.7+1.21.11, Yarn 1.21.11+build.6, Loom 1.19.7 |
| Java 26.1.2 | Unobfuscated HUD toggle and control screen; CI build verified, launch smoke test pending, feature parity incomplete | 25 | Loader 0.19.5, Fabric API 0.155.4+26.1.2, Loom 1.19.7 |
| Java 26.2 | Unobfuscated HUD toggle and control screen; CI build verified, launch smoke test pending, feature parity incomplete | 25 | Loader 0.19.5, Fabric API 0.161.1+26.2, Loom 1.19.7 |
| Java 26.3 | Unobfuscated HUD toggle and control screen; CI build verified, launch smoke test pending, feature parity incomplete | 25 | Loader 0.19.5, Fabric API 0.169.0+26.3, Loom 1.19.7 |

The 1.21.8 and 1.21.9 game adapters target Java 21 bytecode. Current Loom 1.19.7 requires Java 25 for the Gradle runtime, so CI installs both JDK 21 (compiler toolchain) and JDK 25 (Gradle runtime). The 26.3 adapter targets Java 25 bytecode and uses the unobfuscated Minecraft distribution.

Do not infer compatibility from a shared major/minor label. For every target, record exact Minecraft, Fabric Loader, Fabric API, mappings, Loom and JDK versions. Every advertised target must pass its own build and an actual client launch test.

Minecraft 26.1 and newer use the non-obfuscated game distribution and the `net.fabricmc.fabric-loom` plugin ID; no Yarn mappings or remap task should be used. Minecraft 1.21.11 and older use `net.fabricmc.fabric-loom-remap`. Keep these as separate adapters because mappings, rendering, input and build conventions differ.

Minecraft 26.1.2, 26.2 and 26.3 currently have separate build modules with SDL/KeyMapping-native F6 HUD toggles and F7 control screens. Minecraft 26.3 replaces GLFW input handling with SDL and uses extracted GUI render state. The 26.3 adapter therefore starts from a separate Mojang-name HUD bootstrap rather than copying the 1.21.x input and screen classes unchanged. Feature parity is an active porting task, not an implied capability.

The 1.21.8 adapter currently contains the searchable ClickGUI, keybind editor, profile manager, local command interface, configurable HUD modules and visible-scoreboard BedWars overlay. CI build success does not replace the remaining real-client launch, interaction, and performance tests.

# EMBER Client

EMBER is a modular Minecraft client project with a premium dark interface, minigame-aware HUDs, BedWars match utilities, accessibility and practice tools, and a companion Bedrock world.

> **Compatibility note:** Java Edition Fabric mods and Bedrock Edition worlds are different products. The `.mcworld` download is a Bedrock companion experience (maps, tutorials, settings demonstrations and supported resource/behavior-pack content); it does not install or run the Java Fabric client or Java client modules.

## Roadmap

The active product plan is tracked in [ROADMAP.md](ROADMAP.md), covering 270 implementation items across the client core, GUI, BedWars, accessibility, private testing, Minecraft version adapters, Bedrock companion, publishing and quality gates. Roadmap checkboxes are only marked complete after verification.

## Project goals

- Client-side Fabric mod for Minecraft Java Edition.
- Version-specific adapters from Java 1.21.8 through the 26.x line, including a target for 26.3 once its Fabric toolchain and mappings are verified.
- Shared, version-independent module, settings, profile and HUD model.
- Premium dark ClickGUI, searchable modules, draggable HUD editor and saved profiles.
- Minigame packs for BedWars, SkyWars, Duels, The Bridge and practice modes.
- Private Paper-based test server and anti-cheat telemetry lab for controlled testing.
- Separate Bedrock companion world distributed as `.mcworld`.

## Compatibility strategy

A single Fabric JAR is not assumed to work across every Minecraft release. EMBER uses a shared core plus isolated version adapters. Each adapter is built and tested against its exact Minecraft, Fabric Loader, Fabric API, mappings and Java toolchain combination.

The initial supported baseline is Java Edition 1.21.8. Newer 1.21.x and 26.x targets are added as independent build targets only after their dependencies are confirmed. The requested 26.3 target is tracked explicitly and must not be advertised as working until CI builds and a launch smoke test pass.

## Repository layout

```text
.
├── common/                 # Minecraft-independent client logic
├── fabric/                 # Fabric entrypoint and version adapters
├── gamemodes/              # BedWars, SkyWars, Duels, Bridge and practice
├── bedrock/                # Bedrock companion world and pack sources
├── lab/                    # Private server and anti-cheat test environment
├── docs/                   # Architecture, development and compatibility notes
├── build.gradle
├── settings.gradle
└── gradle.properties
```

## Installation (development)

1. Install the JDK required by the selected Minecraft target.
2. Install the matching Fabric Loader for that Minecraft version.
3. Build the corresponding adapter with Gradle.
4. Copy the generated adapter JAR into the Fabric `mods` directory.

Release downloads will be published per Minecraft version; do not install a JAR built for a different game version.

## Bedrock companion world

The `bedrock/` directory contains source assets and packaging instructions for a Bedrock `.mcworld`. The world is independent of the Java mod. Bedrock add-on capabilities vary by game version and platform, so every pack is versioned and validated separately.

## Safety and server testing

EMBER's experimental gameplay features are intended for private worlds and servers where the operator has permission. The lab is designed to measure server-side movement/combat signals, verify legitimate client behavior, and identify false positives. It is not intended to evade public-server anti-cheat or conceal prohibited automation.

## Status

Early development. No release JAR or Bedrock world should be considered production-ready until CI and in-game smoke tests pass.

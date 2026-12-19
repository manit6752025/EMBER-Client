<div align="center">

<img src="assets/ember-logo.svg" width="82%" alt="EMBER Client"/>

**A modular Minecraft client with a premium dark interface, minigame-aware HUDs and a private test lab.**
Note this client has hacking or cheating features though they my be disabled

[![Status](https://img.shields.io/badge/status-early%20development-FF6A00?style=for-the-badge&labelColor=090A0F)](ROADMAP.md)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.8%20baseline-FFB000?style=for-the-badge&labelColor=090A0F)](#compatibility)
[![Fabric](https://img.shields.io/badge/Fabric-Java%20Edition-D93A0B?style=for-the-badge&labelColor=090A0F)](#compatibility)
[![License](https://img.shields.io/github/license/manit6752025/EMBER-Client?style=for-the-badge&color=6C3BFF&labelColor=090A0F)](LICENSE)

[![Stars](https://img.shields.io/github/stars/manit6752025/EMBER-Client?style=flat-square&color=FF6A00)](https://github.com/manit6752025/EMBER-Client/stargazers)
[![Release](https://img.shields.io/github/v/release/manit6752025/EMBER-Client?include_prereleases&style=flat-square&color=FFB000)](https://github.com/manit6752025/EMBER-Client/releases)
[![Issues](https://img.shields.io/github/issues/manit6752025/EMBER-Client?style=flat-square&color=D93A0B)](https://github.com/manit6752025/EMBER-Client/issues)

[Website](https://manit6752025.github.io/EMBER-Client/) · [Roadmap](ROADMAP.md) · [Controls](#in-game-controls) · [Commands](#chat-commands) · [Contribute](CONTRIBUTING.md)

</div>

> **Compatibility note:** Java Edition Fabric mods and Bedrock Edition worlds are different products. The `.mcworld` download is a Bedrock companion experience (maps, tutorials, settings demonstrations and supported resource/behavior-pack content). It does not install or run the Java Fabric client.

---

## Contents

[What EMBER is](#what-ember-is) · [Status](#status) · [In-game controls](#in-game-controls) · [Chat commands](#chat-commands) · [Compatibility](#compatibility) · [Architecture](#architecture) · [Build it](#build-it-development) · [Safety](#safety-and-server-testing) · [Roadmap progress](#roadmap-progress)

## What EMBER is

- 🎛️ **Dark ClickGUI** that never pauses the game, with searchable modules, a draggable HUD editor and saved profiles on the way.
- 📊 **Core HUDs:** FPS counter, coordinates, keystrokes and a Focus indicator.
- 🏆 **Minigame packs:** BedWars match utilities first, then SkyWars, Duels, The Bridge and practice modes.
- ♿ **Accessibility and visual customization** designed in from the start.
- 🧪 **Private test lab:** a Paper-based server for measuring server-side movement and combat signals and finding false positives.
- 🪨 **Bedrock companion world:** a separate `.mcworld`, not a port of the Java mod.

## Status

**Early development.** No release JAR or Bedrock world should be treated as production-ready until CI and in-game smoke tests pass. A roadmap item is only ticked after implementation, tests, documentation and a verified build.

| Area | State |
|---|---|
| ClickGUI, FPS / coordinates / keystrokes HUDs, Focus indicator | First slice in the 1.21.8 adapter |
| `.ember` chat commands, keybinds saved to config | First slice |
| Draggable HUD editor, module search, per-module settings, profiles | In progress |
| BedWars, SkyWars, Duels, Bridge, practice packs | Planned |
| Private test lab | Planned |
| Bedrock companion world | Planned |

## In-game controls

Available in the 1.21.8 Fabric adapter:

| Input | Action |
|---|---|
| `Right Shift` | Open the EMBER ClickGUI |
| `F6` | Toggle FPS counter |
| `F7` | Toggle coordinates |
| `F8` | Toggle keystrokes HUD |
| Hold `Left Alt` | Show the temporary Focus indicator |

Toggle modules stay enabled until switched off. Hold modules are active only while the key is physically held.

## Chat commands

Client-side only. Nothing is sent to the server.

```text
.ember help
.ember clickgui open
.ember features
.ember toggle fps
.ember bind fps F9
.ember bind focus SPACE
.ember mode fps hold
.ember mode fps toggle
.ember on coords
.ember off keystrokes
```

Binds and modes are saved to `config/ember/keybinds.properties`. Symbolic keys supported so far: F1–F12, SPACE, LALT/RALT, LSHIFT/RSHIFT, LCTRL/RCTRL and W/A/S/D.

## Compatibility

A single JAR is never assumed to work across Minecraft releases. EMBER uses a shared core plus isolated version adapters, and each adapter is built and tested against its exact Minecraft, Fabric Loader, Fabric API, mappings and Java toolchain.

| Target | Status |
|---|---|
| Java 1.21.8 | Baseline adapter; CI build and tests run on every main update. In-game launch testing is still required. |
| Java 1.21.9–1.21.11 | Separate adapters built against their exact game and Fabric API versions; in-game launch testing is still required. |
| 26.x line | Porting work in progress. Not included in CI or release downloads until the code is migrated to Mojang's unobfuscated names and passes its own build tests. |
| Bedrock | Separate companion world |

Release downloads will be published per Minecraft version. Never install a JAR built for a different game version.



## Editable client configuration

The verified release adapters store their supported client settings in `.minecraft/config/ember/client.yml`: Fabric 1.21.8–1.21.11 and Forge 1.8.9. The separate 26.x source port is not yet a supported build or release target. The modern Fabric adapters persist module enablement, keybinds and toggle/hold modes; Forge 1.8.9 currently persists its three HUD visibility settings. The file is generated on first save and can be edited while Minecraft is closed. Modern adapters validate the schema version, ignore invalid values in favour of safe defaults, and use a temporary file with an atomic replace where supported. Existing 1.21.x `keybinds.properties` files are imported when no YAML file exists. See [docs/client.example.yml](docs/client.example.yml) for the modern schema. This is a deliberately small YAML subset for EMBER's own settings, not a general-purpose YAML interpreter.

Fabric 26.x also supports local settings profiles through `.ember profile save <name>`, `.ember profile load <name>` and `.ember profile list`. Profile names are restricted to letters, digits, `_` and `-`; profile files are stored locally under `config/ember/profiles/` and are never uploaded.

## Release asset layout

Each full release publishes a version-matched Java client JAR and install ZIP for the verified targets: Fabric 1.21.8, 1.21.9, 1.21.10 and 1.21.11, plus Forge 1.8.9. Each Fabric install ZIP bundles its exact JAR, installation notes and matching original EMBER BedWars resource pack, so users do not need to generate the pack themselves. The 26.x source port is kept separate until its Mojang-mappings migration and CI builds are complete. The resource pack is selected in Minecraft's Resource Packs screen after installation; it is not silently enabled. The release also includes `SHA256SUMS.txt` and GitHub's source-code ZIP/TAR.GZ archives. A `.mcworld` is published only when a genuine exported Bedrock world passes packaging validation.

## Architecture

```mermaid
flowchart LR
  C["common/<br/>Minecraft-independent logic"] --> F["fabric/<br/>entrypoint + version adapters"]
  G["gamemodes/<br/>BedWars, SkyWars, Duels, Bridge"] --> C
  F --> A["1.21.8"]
  F --> B["newer 1.21.x"]
  F --> D["26.x"]
  L["lab/<br/>private server + telemetry"] -.-> F
  R["bedrock/<br/>companion world"]
```

```text
.
├── common/       Minecraft-independent client logic
├── fabric/       Fabric entrypoint and version adapters
├── gamemodes/    BedWars, SkyWars, Duels, Bridge and practice
├── bedrock/      Bedrock companion world and pack sources
├── lab/          Private server and anti-cheat test environment
├── docs/         Architecture, development and compatibility notes
├── asset/        Logos
└── website/      Project site (GitHub Pages)
```

## Build it (development)

1. Install the JDK required by the Minecraft target you want.
2. Install the matching Fabric Loader for that Minecraft version.
3. Build the adapter with Gradle (`./gradlew build`).
4. Copy the generated adapter JAR into your Fabric `mods` folder.

## Safety and server testing

EMBER's public-server scope is HUDs, accessibility, information, cosmetics, practice and ordinary client customization. Experimental mechanics and anti-cheat testing are isolated to private worlds and servers where the operator has given permission.

The lab exists to measure server-side signals, verify legitimate client behavior and find false positives. EMBER does not include and will not accept anti-cheat bypass, stealth, evasion or concealed automation.

## Roadmap progress

Snapshot from 6 December 2026. The live numbers are on the [project website](https://manit6752025.github.io/EMBER-Client/#roadmap) and in [ROADMAP.md](ROADMAP.md).

| Phase | Done | In progress | Items |
|---|---:|---:|---:|
| 0 Architecture and engineering | 3 | 0 | 25 |
| 1 Premium GUI | 5 | 2 | 25 |
| 2 Core HUD and quality of life | 7 | 3 | 35 |
| 3 BedWars and minigames | 1 | 2 | 35 |
| 4 Visual customization and accessibility | 0 | 0 | 20 |
| 5 Private-world lab | 2 | 6 | 25 |
| 6 Minecraft version support | 1 | 5 | 20 |
| 7 Bedrock companion | 0 | 0 | 15 |
| 8 Distribution and publishing | 0 | 0 | 25 |
| 9 Quality and security | 5 | 0 | 25 |
| 10 Extensibility and community | 0 | 0 | 20 |
| 11 Legacy compatibility and in-game HUD | 2 | 4 | 10 |
| 12 Navigation and orientation | 0 | 1 | 10 |
| **Total** | **26** | **23** | **290** |

## Contributing

Read [ROADMAP.md](ROADMAP.md), [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md), [ACCESSIBILITY.md](ACCESSIBILITY.md) and the [Code of Conduct](CODE_OF_CONDUCT.md) first. Keep Minecraft internals in version-specific adapters, add tests for parsers, settings and config migrations, and don't copy other clients' code, assets or branding.

## License

[MIT](LICENSE). EMBER is not affiliated with Mojang Studios or Microsoft. Minecraft is a trademark of Mojang.

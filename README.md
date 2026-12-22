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

| Area | Current source-tree state |
|---|---|
| ClickGUI and HUD utilities | 1.21.8 feature baseline; FPS, coordinates, keystrokes and Focus slice also ported to Fabric 1.21.9–1.21.11 and 26.1–26.3 on `main` |
| Remappable controls | EMBER key mappings registered in Minecraft Controls for 1.21.9–1.21.11 and 26.1–26.3 |
| Persistent HUD preferences | Saved locally and atomically to `config/ember/hud.properties` on 1.21.9–1.21.11 and 26.1–26.3 |
| `.ember` chat commands | First slice in the 1.21.8 feature baseline |
| Draggable HUD editor, module search, per-module settings and profiles | In progress |
| BedWars, SkyWars, Duels, Bridge and practice packs | Planned |
| Private test lab | Test suite and isolation checks in CI |
| Bedrock companion world | Generated and archive-validated BedWars practice world in v0.0.3 |

The newer adapter feature ports on `main` are not included in the already-published v0.0.3 binaries. See [Compatibility](#compatibility) and [Release asset layout](#release-asset-layout) for the distinction.

## In-game controls

Default controls for the initial HUD/ClickGUI feature slice:

| Default input | Action |
|---|---|
| `Right Shift` | Open the EMBER ClickGUI |
| `F6` | Toggle FPS counter |
| `F7` | Toggle coordinates |
| `F8` | Toggle keystrokes HUD |
| Hold `Left Alt` | Show the Focus indicator when enabled |

On Fabric 1.21.9–1.21.11 and 26.1–26.3, these are registered EMBER entries in **Options → Controls → EMBER Client** and can be rebound there. The 1.21.8 baseline retains its own original input implementation. HUD toggle state is saved across restarts on the newer adapters; hold inputs remain active only while pressed.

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

A single JAR is never assumed to work across Minecraft releases. EMBER uses isolated version adapters, and each adapter is built against its exact Minecraft, Fabric API, mappings and Java toolchain.

### Published v0.0.3 assets

The already-published release contains:
| Target | Published binary status |
|---|---|
| Java 1.21.8 (Fabric) | Early-access feature baseline. In-game launch testing is still required. |
| Java 1.21.9–1.21.11 (Fabric) | Minimal version-specific compatibility adapters; the newer GUI/HUD feature ports below are not in these release assets. |
| Java 26.1–26.3 (Fabric) | Minimal Mojang-mapped Java 25 compatibility adapters; the newer HUD/GUI feature ports below are not in these release assets. |
| Forge 1.8.9 | Separate legacy Forge adapter. In-game launch testing is still required. |
| Bedrock | Separate generated `.mcworld` practice arena; it is not a Java mod. |

### Current `main` branch (unreleased source changes)

The latest source tree now compiles the first HUD/ClickGUI feature slice independently on all seven Fabric targets:
- **1.21.9–1.21.11:** FPS, coordinates, keystrokes, Focus indicator, ClickGUI toggles, remappable Controls entries and persistent HUD settings.
- **26.1–26.3:** the same starter feature slice using each version's Mojang-mapped/extraction-based APIs, remappable Controls entries and persistent HUD settings.
- **1.21.8:** retains the original feature baseline.

The newer feature ports are source changes on `main`; they have not been republished as release downloads yet. CI confirms compilation, JAR metadata and archive creation, but it does not replace an in-game launch and interaction test. Never install a JAR on a different game version.



## Editable client configuration

On Fabric 1.21.9–1.21.11 and 26.1–26.3 in the current source tree, HUD preferences are stored locally in `.minecraft/config/ember/hud.properties`. The `fps`, `coordinates`, `keystrokes` and `focus` values are written using a temporary file and atomic replacement; missing or malformed settings fall back to safe defaults. No settings are uploaded.

The newer adapters register EMBER hotkeys with Fabric's keybinding API, so users can change them in Minecraft's Controls menu. Minecraft persists those key assignments in its own options file. These source-tree improvements are not included in the previously published v0.0.3 JARs.

## Release asset layout

The published v0.0.3 release has eight independent Java JARs (seven Fabric targets plus Forge 1.8.9), eight matching install ZIPs, six optional resource-pack ZIPs, the Bedrock `.mcworld` and `SHA256SUMS.txt`. Its newer 1.21.9–26.3 JARs are minimal compatibility baselines. The HUD/ClickGUI, remappable-controls and settings-persistence improvements described above are later `main`-branch source changes and require a future versioned release before users can download them.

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

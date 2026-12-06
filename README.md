# EMBER Client

EMBER is a modular Minecraft client project with a premium dark interface, minigame-aware HUDs, BedWars match utilities, accessibility and practice tools, and a companion Bedrock world.

> **Compatibility note:** Java Edition Fabric mods and Bedrock Edition worlds are different products. The `.mcworld` download is a Bedrock companion experience (maps, tutorials, settings demonstrations and supported resource/behavior-pack content); it does not install or run the Java Fabric client or Java client modules.

## Roadmap

The active product plan is tracked in [ROADMAP.md](ROADMAP.md), covering 270 implementation items across the client core, GUI, BedWars, accessibility, private testing, Minecraft version adapters, Bedrock companion, publishing and quality gates. Roadmap checkboxes are only marked complete after verification.

## Project goals

- Client-side Fabric mod for Minecraft Java Edition.
- Version-specific Fabric adapters for Java 1.21.8–1.21.11 and 26.1.2–26.3, plus an isolated Forge 1.8.9 adapter now entering its own Java 8 build verification.
- Shared, version-independent module, settings, profile and HUD model.
- Premium dark ClickGUI, searchable modules, draggable HUD editor and saved profiles.
- Minigame packs for BedWars, SkyWars, Duels, The Bridge and practice modes.
- Private Paper-based test server and anti-cheat telemetry lab for controlled testing.
- Separate Bedrock companion world distributed as `.mcworld`.

## Compatibility strategy

A single Fabric JAR is not assumed to work across every Minecraft release. EMBER uses a shared core plus isolated version adapters. Each adapter is built and tested against its exact Minecraft, Fabric Loader, Fabric API, mappings and Java toolchain combination.

The 1.21.8 adapter is the feature-rich baseline. 1.21.9–1.21.11 have separate source/build targets carrying the current feature implementation. 26.1.2, 26.2 and 26.3 have separate unobfuscated adapters with native key mappings, GUI, HUD, effects, CPS and inventory overview. All seven modern Fabric targets and the Forge 1.8.9 adapter pass their compile jobs; clean-instance launch and interaction smoke tests remain outstanding.

## Repository layout

```text
.
├── common/                 # Minecraft-independent client logic
├── fabric/                 # Fabric entrypoint and version adapters
├── legacy/1.8.9/           # Isolated Forge 1.8.9 client adapter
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

Release downloads will be published per Minecraft version family; do not install a JAR built for a different game version. The 26.x adapters use Java 25 and the new unobfuscated/SDL toolchain.

## Bedrock companion world

The `bedrock/` directory contains source assets and packaging instructions for a Bedrock `.mcworld`. The world is independent of the Java mod. Bedrock add-on capabilities vary by game version and platform, so every pack is versioned and validated separately.

## Safety and server testing

EMBER's experimental gameplay features are intended for private worlds and servers where the operator has permission. The lab is designed to measure server-side movement/combat signals, verify legitimate client behavior, and identify false positives. It is not intended to evade public-server anti-cheat or conceal prohibited automation.

## Status

Early-access development. The first GitHub release is scoped to the CI-built Java 1.21.8 adapter plus original resource-pack ZIPs. It is a prerelease until a real Minecraft launch and interaction smoke test is recorded; no Bedrock world is included.


## In-game controls (1.21.8 adapter)

The 1.21.8 adapter currently includes a searchable, category-based ClickGUI, keybind editor, profile manager, configurable HUD modules and local `.ember` command interface. Default controls:

| Input | Action |
|---|---|
| Right Shift | Open the EMBER ClickGUI |
| P | Toggle active potion-effect tracker |
| O | Toggle left/right clicks-per-second HUD |
| F6 | Toggle FPS counter |
| F7 | Toggle coordinates |
| F5 | Toggle cardinal direction and yaw HUD |
| F8 | Toggle keystrokes HUD |
| F9 | Toggle ping HUD |
| F10 | Toggle local clock |
| F11 | Toggle sprint indicator |
| F12 | Toggle armour status |
| F4 | Toggle live hotbar inventory overview |
| F5 | Toggle cardinal direction and yaw HUD |
| Hold Left Alt | Show the temporary Focus indicator |

The ClickGUI is non-pausing and uses the EMBER dark interface. Toggle modules remain enabled until switched off; hold modules are active only while the key is physically held.

### EMBER command interface

Type these in the Minecraft chat:

```text
.ember help
.ember clickgui open
.ember features
.ember toggle effects
.ember toggle cps
.ember toggle fps
.ember bind fps F9
.ember bind focus SPACE
.ember mode fps hold
.ember mode fps toggle
.ember on coords
.ember off keystrokes
.ember profile save bedwars
.ember profile load bedwars
.ember profile list
.ember bedwars
.ember hud edit
```

These are client-side chat commands and are not sent to the server. The command layer is intentionally limited to local client settings and HUD controls.

Keybinds and toggle/hold modes can be changed from chat and are saved to `config/ember/keybinds.properties`. Local profiles can be saved, loaded and listed with `.ember profile save <name>`, `.ember profile load <name>` and `.ember profile list`; profiles are stored under `config/ember/profiles/` using atomic file replacement. The GUI keybind editor supports press-to-capture and TOGGLE/HOLD modes; conflicting bindings and the reserved Right Shift key are rejected. Symbolic keys include letters, digits, F1–F12, arrows, navigation keys, modifiers and punctuation. Profiles can be saved/loaded from the GUI or CLI. Resizable HUD editing, profile import/export, per-module settings and full BedWars server templates remain in development. The drag-and-drop HUD editor is available from the ClickGUI or `.ember hud edit`; positions save to `config/ember/hud.properties`. The adapter has passed a CI build, but still needs an actual Minecraft launch and interaction test before release.


### BedWars visible-state overlay

The BedWars HUD module reads only the visible sidebar scoreboard and is enabled with `.ember on bedwars` or from the ClickGUI. It uses a conservative shared parser for match phase, timer, resource counts and explicit team-bed labels. Unknown scoreboard layouts remain unknown rather than being guessed. Enable it in the ClickGUI or with `.ember on bedwars`; its key is unbound by default. See [the parser notes](docs/BEDWARS-PARSER.md).


### Version adapter status

- **1.21.8:** feature-rich baseline; CI build verified.
- **1.21.9–1.21.11:** separate adapters; CI builds verified after the 1.21.9 rendering API adjustment.
- **26.1.2 / 26.2 / 26.3:** separate unobfuscated adapters with F6 HUD toggle and F7 control screen; all three CI builds pass, but launch smoke tests and full feature parity remain outstanding.

The 26.x control adapter now includes native P effect tracking, O CPS, F6 master HUD, F7 ClickGUI, F8 FPS, F9 coordinates, F10 keystrokes, F11 inventory overview, F12 cardinal direction/yaw HUD and an R hold-mode focus module. The 1.21.x adapters additionally include a draggable live hotbar inventory overview (F4) and cardinal direction/yaw HUD (F5). Its local CLI supports `.ember features`, `.ember bind <id> <key>`, `.ember toggle <id>` and `.ember mode <id> <toggle|hold>`. Symbolic key names include A–Z, 0–9, F1–F12, SPACE, arrows and common modifiers. Full parity with the 1.21.x client is still in progress.

See [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md) for exact toolchain versions and [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for build, launch and test commands.


## EMBER BedWars 16x resource pack

The repository includes an original, lightweight 16x overlay pack with six short swords, an EMBER totem and a reduced-height player fire overlay. Generate the versioned ZIPs locally with:

```bash
python3 resourcepacks/ember-bedwars-16x/generate.py
```

The generated variants target Java 1.21.8, 1.21.9–1.21.10, 1.21.11, 26.1, 26.2 and 26.3. They are separate from the Fabric client JAR. Put EMBER above another pack in Minecraft's resource-pack order to override only the sword, totem and fire textures.

Compatibility notes and creator links for Tightfault Revamp Edit, Great Bedwars 16x, Better Bedwars and 26mph's Banger 16x are in [the resource-pack README](resourcepacks/ember-bedwars-16x/README.md). EMBER does not redistribute the ARR packs' textures.

## First release

The historical v0.0.1 workflow built the 1.21.8 client JAR and original resource-pack ZIPs. New full releases use `.github/workflows/release-matrix.yml` to build version-specific JARs for 1.8.9 Forge and 1.21.8–26.3 Fabric, verify each artifact, bundle the original resource-pack variants and publish SHA-256 checksums. A `.mcworld` is only attached when a complete Bedrock world exported from Minecraft is supplied under `bedrock/world/`; the pipeline refuses to fabricate an invalid world. Modrinth and CurseForge publishing remain deferred.

To create the first release, open **Actions → Build and release EMBER v0.0.1 → Run workflow**, select `main`, and keep the version at `0.0.1`. The workflow creates the v0.0.1 tag and GitHub prerelease from the selected main revision.


## Forge 1.8.9 adapter

The separate `legacy/1.8.9` project targets Forge 11.15.1.2318 with Java 8 and Gradle 2.14.1. It includes FPS, coordinate and cardinal direction/yaw HUDs (F6/F7/F5), a small non-pausing control screen, and `/ember gui|fps|coords|direction` commands. It still needs a real 1.8.9 launch and interaction test. It is intentionally isolated from modern Fabric builds and is not advertised as supported until its legacy CI build and in-game launch test pass.

## Private lab YAML

The private test harness retains settings in `lab/ember-lab.yml`. It is disabled by default, loopback-only by default, and supports observable test scenarios and privacy-conscious telemetry. It does not contain an anti-cheat bypass; see [lab documentation](lab/README.md).

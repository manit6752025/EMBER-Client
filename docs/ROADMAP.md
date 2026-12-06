# EMBER Client — Product Roadmap

> A modular, multi-version Minecraft Java client and a separate Bedrock companion. A feature is complete only after implementation, tests, documentation and a verified build.

## Product rules
- Original implementations inspired by the breadth and UX of clients such as Aoba and Wurst; do not copy their code, assets or branding.
- Public-server scope: HUDs, accessibility, information, cosmetics, practice and ordinary client customization.
- No anti-cheat bypass, stealth, evasion, concealed automation or undetectable public-server cheating.
- Experimental mechanics and anti-cheat testing are isolated to private worlds/servers with permission.
- Never advertise a Minecraft version until its adapter builds and launches on that exact version.
- Java Fabric mod and Bedrock world/add-on are separate deliverables.

Status: [ ] planned · [~] in progress · [x] implemented and verified. All items start planned.

## Phase 0 — Architecture and engineering (F001–F025)
- [ ] F001 Shared-core and adapter architecture
- [ ] F002 Fabric client adapter for initial supported version
- [ ] F003 Version-specific adapter modules
- [ ] F004 Gradle wrapper and dependency locking
- [ ] F005 Java toolchain policy
- [ ] F006 Client bootstrap and lifecycle
- [x] F007 Module registry and metadata
- [x] F008 Typed settings model
- [ ] F009 Setting validation and migrations
- [x] F010 Lifecycle-safe event bus
- [ ] F011 Tick/render/input/world event abstractions
- [ ] F012 Atomic config persistence
- [ ] F013 Profile storage and switching
- [ ] F014 Structured logging and diagnostics
- [ ] F015 Crash recovery mode
- [ ] F016 Unit and integration test harness
- [ ] F017 Game launch smoke tests
- [ ] F018 Dependency and license inventory
- [ ] F019 Performance budgets and profiling
- [ ] F020 Accessibility foundations
- [ ] F021 Localization framework
- [ ] F022 Experimental feature flags
- [ ] F023 Build metadata and version stamping
- [ ] F024 Reproducible artifacts
- [ ] F025 Architecture and API documentation

## Phase 1 — Premium GUI (F026–F050)
- [~] F026 Premium dark ClickGUI
- [ ] F027 Animated navigation and transitions
- [ ] F028 Reduced-motion mode
- [x] F029 Searchable module browser
- [x] F030 Category navigation
- [ ] F031 Module cards, descriptions and tags
- [ ] F032 Live setting controls
- [ ] F033 Setting reset and defaults
- [x] F034 Keybind editor
- [x] F035 Keybind conflict detection
- [~] F036 Draggable HUD editor now exposes Direction/Compass, Dimension/Biome and Java Heap elements on all seven modern Fabric adapters; 1.21.x and 26.x layouts persist coordinates, `.ember hud edit` opens the 26.x editor, and compass strip moves with its panel; build, runtime drag/persistence and full HUD coverage remain
- [ ] F037 HUD resize, anchors and scaling
- [ ] F038 HUD element visibility controls
- [ ] F039 Theme and accent editor
- [ ] F040 Preset themes
- [ ] F041 In-game notification/toast system
- [ ] F042 GUI layout persistence
- [x] F043 Profile manager
- [ ] F044 Profile import/export
- [ ] F045 Profile diff, backup and restore
- [ ] F046 First-run onboarding
- [ ] F047 Quick settings search
- [ ] F048 Keyboard/controller navigation
- [ ] F049 High-contrast UI
- [ ] F050 UI localization and text scaling

## Phase 2 — Core HUD and quality of life (F051–F085)
- [x] F051 FPS display
- [~] F052 Ping display and history
- [x] F053 Coordinates and facing
- [~] F054 Dimension and biome identifiers integrated on all seven Fabric adapters and Forge 1.8.9; build/runtime verification pending
- [x] F055 Clock and session timer
- [~] F056 Java heap usage monitor implemented across all seven modern Fabric adapters; frame-time sampling and live build verification pending
- [x] F057 Local CPS counter
- [x] F058 Keystrokes HUD
- [ ] F059 Sprint/sneak indicators
- [~] F060 Armor and durability HUD
- [~] F061 Held item, durability and attack cooldown HUD integrated with inventory overview on 1.21.x and 26.x; runtime layout verification pending
- [x] F062 Potion/status effect tracker
- [~] F063 Inventory overview
- [ ] F064 Equipment comparison
- [ ] F065 Chat timestamps and filters
- [ ] F066 Chat scale/readability
- [ ] F067 Screenshot manager
- [ ] F068 Waypoint manager
- [ ] F069 Minimap/atlas with privacy controls
- [~] F070 Direction HUD uses shared eight-way heading math and an eight-tick compass strip across all seven modern Fabric adapters; its compass panel is movable and the strip follows the saved position; Forge parity, precision/palette settings and runtime checks remain
- [ ] F071 Crosshair editor
- [ ] F072 Scoreboard styling
- [ ] F073 Tab-list readability
- [ ] F074 Advancement/toast history
- [x] F075 Session statistics
- [ ] F076 Death-location marker where observable
- [ ] F077 Resource-pack profile switcher
- [ ] F078 Subtitle accessibility helpers
- [ ] F079 UI safe-area controls
- [ ] F080 Particle density preferences
- [ ] F081 FOV presets
- [ ] F082 Camera sensitivity profiles
- [ ] F083 Colour-blind indicators
- [ ] F084 Per-world visual profiles
- [ ] F085 Per-server visual profiles

## Phase 3 — BedWars and minigames (F086–F120)
- [~] F086 BedWars match HUD
- [~] F087 Configurable scoreboard parser
- [ ] F088 Team roster/status from visible game data
- [ ] F089 Bed status from explicit scoreboard/chat signals
- [ ] F090 Match phase and timer
- [ ] F091 Resource counter and history
- [ ] F092 Searchable shop cost reference
- [ ] F093 Manual purchase checklist
- [ ] F094 Inventory/loadout overview
- [ ] F095 Armour and tool tier indicators
- [ ] F096 Team upgrade checklist
- [ ] F097 Map notes and user callouts
- [ ] F098 Party/session notes
- [ ] F099 BedWars server profile presets
- [ ] F100 Bridge practice course in private world
- [ ] F101 Bridging timing and accuracy stats
- [ ] F102 Void/death/respawn statistics
- [ ] F103 Elimination stats from announced events
- [ ] F104 Match history from locally observed events
- [ ] F105 SkyWars HUD preset
- [ ] F106 Duels HUD preset
- [ ] F107 Build Battle HUD preset
- [ ] F108 Arcade/minigame HUD presets
- [ ] F109 Generic scoreboard templates
- [x] F110 Parser fixture suite
- [~] F111 Unknown-state handling and parser diagnostics added to the shared visible-scoreboard parser; CI verification pending
- [ ] F112 Practice drills and goals
- [ ] F113 Local aim trainer
- [ ] F114 Local movement course timer
- [ ] F115 Private-world replay ghost
- [ ] F116 Replay annotations
- [ ] F117 Minigame overlay performance controls
- [ ] F118 Server-specific layout editor
- [ ] F119 Session export
- [ ] F120 BedWars setup/onboarding guide

## Phase 4 — Visual customization and accessibility (F121–F140)
- [ ] F121 Configurable crosshair presets
- [ ] F122 GUI opacity and blur controls
- [ ] F123 Motion/animation speed controls
- [ ] F124 Scalable fonts
- [ ] F125 High-contrast HUD palette
- [ ] F126 Colour-independent status encoding
- [ ] F127 Subtitle enhancements
- [ ] F128 UI sound preferences
- [ ] F129 Screenshot composition helpers
- [ ] F130 Local cosmetic emblem preview
- [ ] F131 Resource-pack compatibility diagnostics
- [ ] F132 Shader compatibility diagnostics
- [ ] F133 Per-dimension HUD layouts
- [ ] F134 HUD import/export
- [ ] F135 Config schema migration tests
- [ ] F136 Accessibility audit checklist
- [ ] F137 Localization contribution workflow
- [ ] F138 Reduced visual clutter mode
- [ ] F139 Tooltip and help overlays
- [ ] F140 User-controlled privacy settings

## Phase 5 — Private-world lab and anti-cheat validation (F141–F165)
- [ ] F141 Explicit private-lab mode and indicator
- [ ] F142 Local test-world setup
- [x] F143 Paper server template
- [ ] F144 Permissioned anti-cheat integration harness
- [~] F145 Synthetic movement test scenarios
- [~] F146 Synthetic input test scenarios
- [~] F147 Server-side event/violation telemetry
- [ ] F148 False-positive review dashboard
- [ ] F149 Fixture replay
- [ ] F150 Controlled latency/jitter simulation
- [ ] F151 Controlled packet-loss simulation
- [~] F152 Test account and permission checklist
- [ ] F153 Lab-only experimental module namespace
- [ ] F154 Explicit lab server allowlist
- [ ] F155 Experiment audit log
- [ ] F156 Safe lab cleanup scripts
- [ ] F157 Anti-cheat compatibility report for operators
- [ ] F158 Detection regression suite
- [ ] F159 Lab threat model
- [ ] F160 Security review before enabling lab modules
- [x] F161 Test scenario catalogue
- [ ] F162 Server config snapshots
- [ ] F163 Reproducible bug reports
- [~] F164 Lab metrics export
- [~] F165 Lab isolation verification

## Phase 6 — Minecraft version support (F166–F185)
- [ ] F166 Verify 1.21.8 baseline build and launch
- [~] F167 Verify 1.21.9 adapter
- [~] F168 Verify remaining 1.21.x versions individually
- [~] F169 Verify 26.1 adapter when official tooling is available
- [~] F170 Verify 26.2 adapter when official tooling is available
- [~] F171 Verify 26.3 adapter when official tooling is available
- [ ] F172 Per-version dependency/mapping locks
- [x] F173 Per-version compile matrix
- [ ] F174 Per-version unit tests
- [ ] F175 Per-version launch smoke tests
- [ ] F176 Per-version GUI screenshot tests
- [ ] F177 Protocol/server compatibility notes
- [ ] F178 Adapter contract tests
- [ ] F179 Runtime version detection
- [ ] F180 Clear unsupported-version errors
- [ ] F181 Feature capability flags per version
- [ ] F182 Compatibility report generation
- [ ] F183 Version-specific artifact naming
- [ ] F184 Version-specific changelog entries
- [ ] F185 Retired-version support policy

## Phase 7 — Bedrock companion (F186–F200)
- [ ] F186 Bedrock feature parity/scope matrix
- [ ] F187 Validated Bedrock world template
- [ ] F188 Bedrock resource pack
- [ ] F189 Bedrock behaviour pack where appropriate
- [ ] F190 Supported custom UI assets
- [ ] F191 Bedrock companion documentation
- [ ] F192 Automated world packaging validation
- [ ] F193 LevelDB/world integrity checks
- [ ] F194 Manifest UUID/version generation
- [ ] F195 Bedrock version compatibility matrix
- [ ] F196 Clean import test
- [ ] F197 Separate .mcworld artifact
- [ ] F198 Bedrock resource-pack artifact
- [ ] F199 Bedrock release notes
- [ ] F200 Bedrock release validation

## Phase 8 — Distribution and publishing (F201–F225)
- [ ] F201 Modrinth project metadata
- [ ] F202 CurseForge project metadata
- [ ] F203 Modrinth token configuration
- [ ] F204 CurseForge token configuration
- [ ] F205 Stable/beta/alpha channels
- [ ] F206 Tag-triggered release pipeline
- [ ] F207 Existing tag/release skip handling
- [ ] F208 Artifact metadata validation
- [ ] F209 SHA-256 checksums
- [ ] F210 Build provenance
- [ ] F211 SBOM generation
- [ ] F212 Signed checksum manifest
- [ ] F213 Automated release notes
- [ ] F214 GitHub Release publishing
- [ ] F215 Modrinth publishing
- [ ] F216 CurseForge publishing
- [ ] F217 Publishing dry-run mode
- [ ] F218 Missing-secret diagnostics
- [ ] F219 Retry-safe uploads
- [ ] F220 Duplicate upload handling
- [ ] F221 In-client update checker
- [ ] F222 Release notes in client
- [ ] F223 Safe update/rollback guidance
- [ ] F224 Artifact retention policy
- [ ] F225 Publish only tested artifacts

## Phase 9 — Quality and security (F226–F250)
- [x] F226 Java 21 CI build/test
- [x] F227 Java 22 CI build/test
- [x] F228 Java 23 CI build/test
- [x] F229 Java 24 CI build/test
- [x] F230 Java 25 CI build/test
- [ ] F231 Formatting/static analysis
- [ ] F232 Dependency vulnerability scanning
- [ ] F233 CodeQL/static security analysis
- [ ] F234 Secret scanning
- [ ] F235 License compliance checks
- [ ] F236 Unit-test coverage reporting
- [ ] F237 Integration test reporting
- [ ] F238 GUI interaction tests
- [ ] F239 Config migration regression tests
- [ ] F240 Listener/memory leak tests
- [ ] F241 Frame-time/allocation benchmarks
- [ ] F242 Crash report privacy review
- [ ] F243 Security policy
- [ ] F244 Responsible disclosure workflow
- [ ] F245 Release readiness dashboard
- [ ] F246 Compatibility test evidence
- [ ] F247 Performance regression gate
- [ ] F248 Artifact integrity validation
- [ ] F249 Release checklist automation
- [ ] F250 Quality dashboard

## Phase 10 — Extensibility and community (F251–F270)
- [ ] F251 Plugin API with explicit permissions
- [ ] F252 Plugin metadata validation
- [ ] F253 Plugin compatibility checks
- [ ] F254 Plugin trust warnings
- [ ] F255 Plugin isolation boundaries
- [ ] F256 Module SDK
- [ ] F257 Sample plugin
- [ ] F258 Public API documentation
- [ ] F259 In-client searchable help
- [ ] F260 Community preset gallery
- [ ] F261 Preset schema validation
- [ ] F262 Untrusted import warnings
- [ ] F263 Consent-based diagnostic bundles
- [ ] F264 Feedback workflow
- [ ] F265 Accessibility reporting
- [ ] F266 Contribution guide
- [ ] F267 Release support policy
- [ ] F268 Maintainer security checklist
- [ ] F269 Deprecation policy
- [ ] F270 Long-term maintenance plan

## Phase 11 — Legacy compatibility and expanded in-game HUD (F271–F280)
- [x] F271 Isolated Forge 1.8.9 adapter project and client entrypoint
- [~] F272 Legacy FPS/coordinate/direction HUD, F5/F6/F7 toggles and local control GUI (compile verified; launch test pending)
- [x] F273 Java 8 / Gradle 2.14.1 legacy build verification
- [ ] F274 Forge 1.8.9 clean-instance launch and interaction smoke test
- [~] F275 Multi-version release pipeline configured for Forge 1.8.9 and Fabric 1.21.8–26.3; full tagged release still needs execution
- [ ] F276 Create and export a genuine Bedrock practice world
- [ ] F277 Validate .mcworld import on supported Bedrock versions
- [~] F278 Live hotbar inventory overview across modern adapters
- [~] F279 Inventory HUD position persistence and editor integration
- [ ] F280 Automated inventory HUD render/interaction regression tests


## Phase 13 — Client platform expansion (F291–F300)
These are the next product priorities. They are planned until implemented and verified; this phase explicitly excludes bypasses, stealth and concealed automation.

- [ ] F291 Unified account/profile manager with safe local session handling and no credential logging
- [ ] F292 In-game command registry with help, completion, argument validation and aliases
- [ ] F293 ClickGUI window docking, pinning, resizing and persisted layout
- [~] F294 YAML client settings implemented across 1.21.x, 26.x and Forge 1.8.9; atomic writes and 1.21.x properties migration implemented; broader parser validation and live-edit tests remain
- [ ] F295 User-controlled proxy profiles using supported Java networking APIs and clear connection status
- [ ] F296 Addon API with explicit permissions, compatibility metadata and untrusted-addon warnings
- [~] F297 HUD/accessibility/information module expansion; 26.x armor durability HUD is registered, rendered and exposed in ClickGUI; broader parity and private-world practice coverage remain
- [~] F298 Rebindable keybinds with conflict resolution and YAML/profile import-export on modern Fabric; Forge 1.8.9 keybind customization remains
- [~] F299 Per-version release ZIPs configured to bundle the matching JAR, install notes and original resource pack; full release execution and artifact inspection remain
- [ ] F300 Bedrock companion export, import validation and `.mcworld` release gate using a genuine world

## Phase 12 — Navigation and orientation (F281–F290)
- [~] F281 Cardinal direction HUD with live yaw across modern and Forge 1.8.9 adapters (implementation integrated; latest CI pending)
- [~] F282 Shared compass tick and heading calculations now drive the direction HUD across all seven modern Fabric adapters; on-screen ring rendering and user settings remain
- [ ] F283 Direction HUD colour and precision settings
- [ ] F284 World-relative versus camera-relative orientation option
- [~] F285 Direction-panel position persistence now covers all seven modern Fabric adapters and the compass strip follows the saved panel; configurable scaling and runtime resize checks remain
- [ ] F286 Direction indicator accessibility palette
- [~] F287 Shared compass tests cover all eight headings, wraparound, circular ticks and non-finite yaw; adapter-level visual tests remain
- [ ] F288 Coordinate and direction combined layout preset
- [ ] F289 BedWars map callout compass markers (manual user-defined markers only)
- [ ] F290 Orientation HUD performance and visibility tests

## Delivery gates
1. Foundation: tests pass and a real Fabric client launches.
2. GUI: ClickGUI, settings, profiles and HUD editor work in-game and persist.
3. BedWars: parsers pass fixtures and handle unknown formats safely.
4. Version support: every advertised version has its own successful build and launch evidence.
5. Publishing: only tested artifacts are uploaded to configured Modrinth/CurseForge projects.
6. Bedrock: a valid world imports successfully; Java code is never presented as a Bedrock mod.

## Current verified baseline
The repository has a Java shared core, lifecycle-safe event bus, module registry, validated settings, session statistics, searchable dark ClickGUI, local .ember commands, toggle/hold keybinds, atomic profiles, draggable HUD layouts, visible-scoreboard BedWars parsing and HUDs for FPS, coordinates, keystrokes, ping, clock, sprint, armour, effects, CPS, session stats and a live hotbar inventory overview, and a cardinal direction/yaw HUD (F5 on 1.21.x and Forge 1.8.9, F12 on 26.x). Earlier CI passed on Java 21–25, all seven modern Fabric adapters (1.21.8–1.21.11, 26.1.2, 26.2 and 26.3), the new Forge 1.8.9 adapter on Java 8, resource-pack generation and private-lab isolation/YAML tests. The separate full-release workflow is being prepared; the historical v0.0.1 GitHub prerelease already exists. A real Minecraft launch/interaction smoke test is still required, and no genuine Bedrock world or .mcworld has been supplied yet.
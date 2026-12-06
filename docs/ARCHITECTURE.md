# EMBER architecture

## Modules

- **common**: Java-only domain logic. It owns module metadata, typed settings, profile/configuration contracts, session statistics and parsers. It must not import Minecraft, Fabric, rendering or input classes.
- **fabric/1.21.8**: First Fabric adapter. It owns the Fabric entrypoint, Minecraft screens, HUD rendering, input integration and the game-version dependency set.
- **future fabric adapters**: One isolated Gradle project per Minecraft API generation. They implement the same adapter-facing contracts without leaking mappings into common.
- **gamemodes**: BedWars, SkyWars, Duels and practice parsers/presets. Parsers consume locally visible scoreboard/chat data and must return an explicit unknown state when a format is not recognised.
- **bedrock**: Independent Bedrock world/resource/behaviour pack sources. It does not load Java classes.
- **lab**: Permissioned private-world/server test infrastructure, separate from normal public-server modules.

## Dependency direction

`Fabric adapter → common core`

The shared core never depends on a Fabric adapter. UI and game integration call the core through typed APIs. Version adapters may have different Minecraft dependencies, but they should expose equivalent EMBER-level capabilities.

## Module lifecycle

Modules default to disabled. The adapter owns event subscriptions and must unregister them on disable or world/session teardown. Settings are typed, validated and resettable. A module must not start hidden background activity merely because its class was loaded.

## Data and privacy

- Store configuration under the active game directory using atomic writes.
- Do not store Microsoft credentials, session tokens or private chat content.
- Imported profiles and plugin metadata are untrusted input.
- Diagnostic export is opt-in and must redact sensitive values.
- Server-specific parsers are data-driven and must not send network requests.

## Rendering and performance

- Render through supported Fabric HUD/screen APIs rather than broad mixins where possible.
- Avoid allocations in per-frame render callbacks.
- Cache derived display state on ticks and render immutable snapshots.
- Respect vanilla HUD visibility, GUI scale and reduced-motion preferences.

## Version strategy

Minecraft 1.21.x and 26.x have different mapping/remapping conventions. Keep each adapter's Minecraft, Loader, API, mappings, Loom and Java requirements pinned. A shared source tree does not imply a shared binary. Every published JAR is built and tested for its exact target version.

## Feature safety boundary

Public-server functionality is limited to presentation, accessibility, locally observable information and player-directed practice. Experimental mechanics and adversarial validation are kept behind an explicit private-lab boundary for environments where the operator has permission. No module should attempt anti-cheat evasion or concealed automation.

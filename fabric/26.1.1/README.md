# Fabric adapter: Minecraft 1.21.8

This adapter is the first concrete Java Edition client target.

## Toolchain

- Minecraft: 1.21.8
- Java: 21
- Fabric Loader: 0.16.14
- Fabric API: 0.136.1+1.21.8
- Yarn: 1.21.8+build.1
- Fabric Loom remap plugin: 1.19-SNAPSHOT

The coordinates are pinned in `build.gradle`. Update them only after checking the official Fabric metadata and testing the resulting build.

## Current controls

- Press **Right Shift** while in-game to open the EMBER panel.
- Toggle the FPS and coordinates HUD items from the panel.
- Press Escape or choose Done to close the panel.

The current settings are in-memory only. Persistence, keybind customization, HUD dragging, module search and the full premium GUI remain roadmap work.

## Build

From the repository root:

```sh
gradle --no-daemon :fabric-1_21_8:build
```

The distributable remapped JAR is produced in this adapter's `build/libs` directory. Do not publish or advertise support until CI succeeds and the JAR has been launched in a clean 1.21.8 Fabric instance.

# Development and build guide

## Shared core

The core test suite runs on JDK 21, 22, 23, 24 and 25 in CI.

```bash
gradle -Pinclude_fabric=false :common:test
```

## Fabric adapters

Install Gradle 9.9.1 and a JDK 25 runtime. The 1.21.x adapters compile Java 21 bytecode. Loom 1.19.7 currently runs on JDK 25, so use a JDK 25 Gradle runtime with a JDK 21 toolchain installed.

```bash
gradle :fabric-1_21_8:build
gradle :fabric-1_21_9:build
gradle :fabric-1_21_10:build
gradle :fabric-1_21_11:build
```

The 26.x adapters use the unobfuscated Loom plugin family and Java 25 bytecode:

```bash
gradle :fabric-26_1_2:build
gradle :fabric-26_2:build
gradle :fabric-26_3:build
```

The 26.x targets currently have their own SDL-native key mappings, HUD toggle and small control screen. They are not yet feature-equivalent to the 1.21.x client.

## Local 1.21.8 launch

After building, the Loom run configuration can launch a local development client:

```bash
gradle :fabric-1_21_8:runClient
```

Use a disposable game directory and test world. The development run is not a release installation. Verify ClickGUI opening, search, module toggles, hold keybinds, profile persistence, HUD dragging and BedWars sidebar parsing manually.

## Private lab checks

```bash
python3 -m unittest discover -s lab/tests -v
bash -n lab/scripts/check-isolation.sh
python3 -m py_compile lab/scripts/summarize-telemetry.py
python3 lab/scripts/summarize-telemetry.py path/to/run.jsonl
```

For the Paper lab, follow [the lab guide](../lab/README.md) and run its loopback/whitelist preflight before starting the container.

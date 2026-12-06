# EMBER Bedrock companion world

This is a separate Bedrock Edition deliverable. It is **not** a Fabric mod and cannot load Java code or Java client modules.

The planned `.mcworld` will provide:
- a BedWars-inspired practice arena and tutorial space;
- resource-generator and shop layout demonstrations;
- parkour/bridging practice areas where supported by the target Bedrock release;
- optional, separately versioned Bedrock resource/behavior packs.

## Packaging

A valid `.mcworld` is a ZIP archive of a complete Bedrock world folder, including its generated `level.dat` and world database. Start from a world exported by Minecraft Bedrock, place the exported world folder under `bedrock/world/`, then run the packaging script:

```bash
python3 bedrock/package_world.py bedrock/world ./dist/EMBER-Bedrock-Practice.mcworld
```

The script intentionally refuses to package an incomplete folder. A real Bedrock world must be created/exported by Bedrock; fabricating a `level.dat` or LevelDB database would produce a broken download.

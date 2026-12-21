# EMBER Bedrock companion world

This is a separate Bedrock Edition practice world. It is not a Fabric mod and does not load Java client modules.

## Generated release world

The release workflow downloads the official Linux Bedrock Dedicated Server from Mojang's current download metadata, starts it on an isolated runner, creates and saves the EMBER BedWars practice arena, and packages the server-created world as:

`EMBER-BedWars-Practice.mcworld`

The world contains a central arena, four coloured team decks, bridging lanes, a short parkour route, and a creative-mode spawn. It is a self-contained Bedrock world import, not a Java map renamed to `.mcworld`.

## Build locally

On Ubuntu 22.04 or later, with `curl`, `jq`, `unzip`, and the Bedrock server runtime libraries installed:

```sh
chmod +x bedrock/build_world.sh
bedrock/build_world.sh
```

The script requires internet access to fetch the official Bedrock Dedicated Server distribution. It lets BDS create and save the world data itself, then calls the package validator.

## Packaging and validation

A valid `.mcworld` is a ZIP archive of a real Bedrock world folder. The packager refuses an incomplete folder and requires a non-empty LevelDB directory, `level.dat`, and world name metadata. It does not fabricate a LevelDB database or Minecraft world header.

After import, open the world in Bedrock Edition and select Creative mode to explore the practice arena.

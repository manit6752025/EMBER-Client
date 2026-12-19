# EMBER BedWars 16x

This is an original, lightweight PvP overlay pack generated from the pixel-art source in `generate.py`. It adds:

- Six compact short-sword item textures
- A custom EMBER totem
- A low-visibility player fire overlay
- A dark violet/cyan pack icon
- Version-specific pack metadata for Java 1.21.8, 1.21.9–1.21.10, 1.21.11 and the 26.1–26.3 format line. The 26.x pack variants are resource-pack assets only; they do not imply a compatible 26.x client JAR is available.

## Build

Requires Python 3.10+; no third-party packages are needed.

```bash
python3 resourcepacks/ember-bedwars-16x/generate.py
```

ZIP files are written to `resourcepacks/ember-bedwars-16x/dist/`. Each ZIP contains `pack.mcmeta` at its root and can be placed directly in the Minecraft resource-pack folder.

## Existing pack compatibility

EMBER is an overlay, not a repack of another creator's work. Put EMBER above the pack whose sword/fire/totem visuals you want to override. Disable EMBER to restore the underlying pack's textures.

- [Tightfault Revamp Edit](https://modrinth.com/resourcepack/tightfault-revamp-edit/) is listed as MIT on its Modrinth page. This project does not copy its files; users may separately review its source and license.
- [Great Bedwars 16x](https://modrinth.com/resourcepack/great-bedwars-16x/) is listed as ARR. Its files and textures are not included or redistributed here.
- [Better Bedwars](https://modrinth.com/mod/betterbedwars) is listed as ARR. Its files and textures are not included or redistributed here.
- [26mph's Banger 16x](https://www.planetminecraft.com/texture-pack/banger-16x-1-8-9-bedwars-pvp-texture-pack/) is an independently published pack. EMBER does not include its files; use this pack and EMBER as separate layers where the game version allows.

Pack order: existing pack first, **EMBER BedWars 16x above it**. This makes EMBER's short swords, totem and fire overlay take priority while the underlying pack continues to provide its other textures.

## Licensing

EMBER's generated pixel art and generator are original project assets, licensed under the repository's project license. No third-party pack files, branding, logos or textures are bundled. The compatibility links above are references only; their respective creators retain their rights and license terms.

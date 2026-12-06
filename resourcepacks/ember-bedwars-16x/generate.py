#!/usr/bin/env python3
"""Generate EMBER's original 16x BedWars PvP resource-pack variants.

Only Python's standard library is required. The generated PNGs are original
pixel art; no third-party pack files or textures are copied.
"""
from __future__ import annotations

import json
import struct
import zlib
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parent
OUT = ROOT / "dist"

SWORD = [
    "..............H.",
    ".............HL.",
    "............HL..",
    "...........HL...",
    "..........HL....",
    ".........HL.....",
    "........HL......",
    ".......HL.......",
    "......HL........",
    ".....HL.........",
    "....HL..........",
    "...HL...........",
    "..GGG...........",
    "...gg...........",
    "....hp..........",
    ".....p..........",
]

SWORD_PALETTES = {
    "wooden_sword": {"H": "#F4C58A", "L": "#C98A4D", "G": "#A87545", "g": "#70452F", "h": "#6B3F2B", "p": "#E4B56F"},
    "stone_sword": {"H": "#E2E7EA", "L": "#AAB5BD", "G": "#8A969F", "g": "#59636B", "h": "#444C53", "p": "#C8D0D5"},
    "iron_sword": {"H": "#FFFFFF", "L": "#D4E0E8", "G": "#9EADB8", "g": "#687784", "h": "#47515A", "p": "#E5EDF2"},
    "golden_sword": {"H": "#FFF4A3", "L": "#F2CB42", "G": "#D49A20", "g": "#946319", "h": "#6D4A21", "p": "#FFE27A"},
    "diamond_sword": {"H": "#D4FFF9", "L": "#55E4D4", "G": "#269F9D", "g": "#176B77", "h": "#354B64", "p": "#A0FFF1"},
    "netherite_sword": {"H": "#E6D5F7", "L": "#A78BB8", "G": "#796481", "g": "#4E4059", "h": "#342B3D", "p": "#C4A9D7"},
}

def rgba(hex_color: str) -> tuple[int, int, int, int]:
    value = hex_color.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

def encode_png(width: int, height: int, pixels: list[list[tuple[int, int, int, int]]]) -> bytes:
    def chunk(kind: bytes, data: bytes) -> bytes:
        payload = kind + data
        return struct.pack(">I", len(data)) + payload + struct.pack(">I", zlib.crc32(payload) & 0xFFFFFFFF)

    rows = b"".join(b"\x00" + bytes(channel for pixel in row for channel in pixel) for row in pixels)
    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b"")

def save_png(path: Path, pixels: list[list[tuple[int, int, int, int]]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(encode_png(len(pixels[0]), len(pixels), pixels))

def transparent(width: int, height: int) -> list[list[tuple[int, int, int, int]]]:
    return [[(0, 0, 0, 0) for _ in range(width)] for _ in range(height)]

def make_sword(palette: dict[str, str]) -> list[list[tuple[int, int, int, int]]]:
    image = transparent(16, 16)
    colors = {key: rgba(value) for key, value in palette.items()}
    for y, row in enumerate(SWORD):
        if len(row) != 16:
            raise ValueError(f"sword row {y} is not 16 pixels wide")
        for x, symbol in enumerate(row):
            if symbol != ".":
                image[y][x] = colors[symbol]
    # One-pixel dark edge and a small glint make the blade read clearly in motion.
    image[2][13] = rgba("#FFFFFF")
    image[3][12] = rgba("#FFFFFF")
    return image

def make_totem() -> list[list[tuple[int, int, int, int]]]:
    image = transparent(16, 32)
    gold = rgba("#F6C84D")
    light = rgba("#FFF0A3")
    shadow = rgba("#A76A22")
    teal = rgba("#35C8B4")
    deep = rgba("#176B72")
    dark = rgba("#26364C")
    white = rgba("#FFFFFF")

    def rect(x0: int, y0: int, x1: int, y1: int, color: tuple[int, int, int, int]) -> None:
        for y in range(y0, y1):
            for x in range(x0, x1):
                image[y][x] = color

    # Small halo, square head, bright eyes, robe, arms and feet.
    rect(5, 0, 11, 2, light)
    rect(3, 2, 13, 3, gold)
    rect(2, 3, 14, 9, gold)
    rect(3, 9, 13, 10, shadow)
    rect(4, 4, 6, 6, white)
    rect(10, 4, 12, 6, white)
    rect(5, 5, 6, 6, dark)
    rect(10, 5, 11, 6, dark)
    rect(7, 7, 9, 8, shadow)
    rect(5, 10, 11, 12, teal)
    rect(3, 11, 5, 18, deep)
    rect(11, 11, 13, 18, deep)
    rect(5, 12, 11, 25, teal)
    rect(6, 13, 10, 22, gold)
    rect(7, 14, 9, 21, light)
    rect(4, 23, 7, 29, dark)
    rect(9, 23, 12, 29, dark)
    rect(3, 29, 8, 31, deep)
    rect(8, 29, 13, 31, deep)
    rect(7, 11, 9, 12, white)
    return image

def make_low_fire() -> list[list[tuple[int, int, int, int]]]:
    image = transparent(16, 16)
    flame = {
        "1": rgba("#FFF0A6"),
        "2": rgba("#FFB13B"),
        "3": rgba("#F06432"),
        "4": rgba("#B92D39"),
    }
    rows = [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......11.......",
        "......1221......",
        ".....123321.....",
        "....12344321....",
        "...1234433321...",
        "..123443333321..",
        ".12344333333321.",
        "2234433333333322",
    ]
    for y, row in enumerate(rows):
        for x, symbol in enumerate(row):
            if symbol != ".":
                image[y][x] = flame[symbol]
    return image

def make_pack_icon() -> list[list[tuple[int, int, int, int]]]:
    image = [[rgba("#101725") for _ in range(16)] for _ in range(16)]
    violet = rgba("#9B7BFF")
    cyan = rgba("#4DE2D0")
    white = rgba("#F7F4FF")
    for y in range(3, 13):
        for x in range(3, 13):
            if x in (3, 12) or y in (3, 12):
                image[y][x] = violet
    for i in range(3, 12):
        image[i][i] = cyan
        image[i][15 - i] = white
    return image

def build_variant(name: str, version: str, fmt: int | list[int]) -> Path:
    staging = OUT / f"EMBER-BedWars-16x-{version}"
    assets = staging / "assets" / "minecraft" / "textures"
    for item, palette in SWORD_PALETTES.items():
        save_png(assets / "item" / f"{item}.png", make_sword(palette))
    save_png(assets / "item" / "totem_of_undying.png", make_totem())
    save_png(assets / "misc" / "in_fire.png", make_low_fire())
    save_png(staging / "pack.png", scale_nearest(make_pack_icon(), 8))
    pack = {
        "pack": {
            "description": f"EMBER BedWars 16x | {version} | Original PvP textures",
        }
    }
    if isinstance(fmt, int):
        pack["pack"]["pack_format"] = fmt
    else:
        pack["pack"]["min_format"] = fmt
        pack["pack"]["max_format"] = fmt
    (staging / "pack.mcmeta").write_text(json.dumps(pack, indent=2) + "\n", encoding="utf-8")
    archive = OUT / f"EMBER-BedWars-16x-{version}.zip"
    archive.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(archive, "w", ZIP_DEFLATED) as bundle:
        for file in sorted(staging.rglob("*")):
            if file.is_file():
                bundle.write(file, file.relative_to(staging))
    return archive

def scale_nearest(source: list[list[tuple[int, int, int, int]]], factor: int) -> list[list[tuple[int, int, int, int]]]:
    return [[source[y // factor][x // factor] for x in range(len(source[0]) * factor)]
            for y in range(len(source) * factor)]

def main() -> None:
    if OUT.exists():
        for child in OUT.iterdir():
            if child.is_dir():
                import shutil
                shutil.rmtree(child)
            else:
                child.unlink()
    variants = {
        "1.21.8": 64,
        "1.21.9-1.21.10": [69, 0],
        "1.21.11": [75, 0],
        "26.1": [84, 0],
        "26.2": [88, 0],
        "26.3": [97, 1],
    }
    for version, pack_format in variants.items():
        print(build_variant("EMBER", version, pack_format))

if __name__ == "__main__":
    main()

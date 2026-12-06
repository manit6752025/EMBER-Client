#!/usr/bin/env python3
"""Package an exported Minecraft Bedrock world as a .mcworld archive."""
from __future__ import annotations

import argparse
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile


def package_world(source: Path, destination: Path) -> None:
    source = source.resolve()
    destination = destination.resolve()
    if not source.is_dir():
        raise SystemExit(f"World folder does not exist: {source}")

    required = ("level.dat", "db")
    missing = [name for name in required if not (source / name).exists()]
    if missing:
        raise SystemExit(
            "This is not a complete exported Bedrock world. Missing: "
            + ", ".join(missing)
        )
    if not any((source / "db").iterdir()):
        raise SystemExit("The Bedrock world database is empty.")

    destination.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(destination, "w", compression=ZIP_DEFLATED) as archive:
        for path in source.rglob("*"):
            if path.is_file():
                archive.write(path, path.relative_to(source).as_posix())


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("world", type=Path, help="Exported Bedrock world folder")
    parser.add_argument("output", type=Path, help="Output .mcworld path")
    args = parser.parse_args()
    if args.output.suffix.lower() != ".mcworld":
        parser.error("output filename must end in .mcworld")
    package_world(args.world, args.output)
    print(f"Created {args.output}")


if __name__ == "__main__":
    main()

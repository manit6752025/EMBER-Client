import importlib.util
import json
import struct
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

SCRIPT = Path(__file__).resolve().parents[1] / "ember-bedwars-16x" / "generate.py"
SPEC = importlib.util.spec_from_file_location("ember_pack_generator", SCRIPT)
GENERATOR = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(GENERATOR)


class ResourcePackGeneratorTests(unittest.TestCase):
    def test_generates_versioned_packs_with_valid_pngs(self):
        with tempfile.TemporaryDirectory() as directory:
            GENERATOR.OUT = Path(directory) / "dist"
            GENERATOR.main()
            archives = sorted(GENERATOR.OUT.glob("*.zip"))

            self.assertEqual(len(archives), 6)
            for archive in archives:
                with ZipFile(archive) as bundle:
                    names = set(bundle.namelist())
                    self.assertIn("pack.mcmeta", names)
                    self.assertIn("pack.png", names)
                    self.assertIn("assets/minecraft/textures/item/diamond_sword.png", names)
                    self.assertIn("assets/minecraft/textures/item/netherite_sword.png", names)
                    self.assertIn("assets/minecraft/textures/item/totem_of_undying.png", names)
                    self.assertIn("assets/minecraft/textures/misc/in_fire.png", names)

                    metadata = json.loads(bundle.read("pack.mcmeta"))
                    self.assertIn("description", metadata["pack"])
                    for image_name in (
                        "pack.png",
                        "assets/minecraft/textures/item/diamond_sword.png",
                        "assets/minecraft/textures/item/totem_of_undying.png",
                        "assets/minecraft/textures/misc/in_fire.png",
                    ):
                        image = bundle.read(image_name)
                        self.assertTrue(image.startswith(b"\x89PNG\r\n\x1a\n"))
                        width, height = struct.unpack(">II", image[16:24])
                        self.assertGreater(width, 0)
                        self.assertGreater(height, 0)

    def test_sword_textures_are_16_by_16(self):
        for palette in GENERATOR.SWORD_PALETTES.values():
            image = GENERATOR.make_sword(palette)
            self.assertEqual((len(image[0]), len(image)), (16, 16))


if __name__ == "__main__":
    unittest.main()

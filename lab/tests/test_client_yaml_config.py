"""Regression checks for the modern Fabric client YAML settings contract."""
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
VERSIONS = ("1.21.8", "1.21.9", "1.21.10", "1.21.11")


class ClientYamlConfigTests(unittest.TestCase):
    def test_all_modern_adapters_use_client_yml(self):
        for version in VERSIONS:
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            config = (base / "MinecraftConfig.java").read_text()
            entrypoint = (base / "EmberFabricClient.java").read_text()
            with self.subTest(version=version):
                self.assertIn('resolve("client.yml")', config)
                self.assertIn('resolve("client.yml")', entrypoint)

    def test_yaml_schema_and_atomic_persistence_are_implemented(self):
        for version in VERSIONS:
            source = (ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric/EmberFeatures.java").read_text()
            with self.subTest(version=version):
                self.assertIn('yaml.append("version: 1\\nfeatures:\\n")', source)
                self.assertIn("Files.move(temporary, path", source)
                self.assertIn("ATOMIC_MOVE", source)
                self.assertIn("loadYaml(path)", source)


    def test_all_26x_adapters_load_and_persist_yaml(self):
        for version in ("26.1.2", "26.2", "26.3"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures26.java").read_text()
            client = (base / "EmberFabricClient26.java").read_text()
            with self.subTest(version=version):
                self.assertIn("static void load(java.nio.file.Path path)", features)
                self.assertIn("ATOMIC_MOVE", features)
                self.assertIn("saveIfChanged()", features)
                self.assertIn('resolve("config/ember/client.yml")', client)
                self.assertIn("EmberFeatures26.load(", client)

    def test_properties_are_imported_once_for_backwards_compatibility(self):
        source = (ROOT / "fabric/1.21.8/src/main/java/dev/emberclient/fabric/EmberFeatures.java").read_text()
        self.assertIn('resolveSibling("keybinds.properties")', source)
        self.assertIn("loadLegacyProperties(legacy)", source)
        self.assertIn("save(path)", source)



    def test_26x_profile_manager_has_safe_names_atomic_files_and_commands(self):
        for version in ("26.1.2", "26.2", "26.3"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            profiles = (base / "EmberProfiles26.java").read_text()
            client = (base / "EmberFabricClient26.java").read_text()
            with self.subTest(version=version):
                self.assertIn('Pattern.compile("[A-Za-z0-9_-]{1,32}")', profiles)
                self.assertIn("StandardCopyOption.ATOMIC_MOVE", profiles)
                self.assertIn("void save(String name)", profiles)
                self.assertIn("void load(String name)", profiles)
                self.assertIn('case "profile" -> handleProfileCommand(client, args)', client)

    def test_forge_189_persists_hud_preferences_as_yaml(self):
        source = (ROOT / "legacy/1.8.9/src/main/java/dev/emberclient/legacy/EmberLegacy189.java").read_text()
        command = (ROOT / "legacy/1.8.9/src/main/java/dev/emberclient/legacy/EmberLegacyCommand.java").read_text()
        gui = (ROOT / "legacy/1.8.9/src/main/java/dev/emberclient/legacy/EmberLegacyGui.java").read_text()
        self.assertIn('resolve("config/ember/client.yml")', source)
        self.assertIn("StandardCopyOption.ATOMIC_MOVE", source)
        self.assertIn("lastConfigState", source)
        self.assertIn('"  fps:\\n    enabled: "', source)
        self.assertIn('"  direction:\\n    enabled: "', source)
        self.assertIn("persistSettings()", command)
        self.assertIn("persistSettings()", gui)

    def test_parser_rejects_unknown_schema_and_validates_booleans(self):
        source = (ROOT / "fabric/1.21.8/src/main/java/dev/emberclient/fabric/EmberFeatures.java").read_text()
        self.assertIn("if (schema != 1)", source)
        self.assertIn('(enabled.equals("true") || enabled.equals("false"))', source)
        self.assertIn("GLFW.GLFW_KEY_UNKNOWN", source)


if __name__ == "__main__":
    unittest.main()

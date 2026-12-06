"""Static integration and heading-math regression tests for the direction HUD.

These tests validate the cardinal conversion and ensure every supported source
adapter contains a registered, rendered direction feature. They do not replace
launching Minecraft and checking the live HUD.
"""
from pathlib import Path
import math
import unittest

ROOT = Path(__file__).resolve().parents[2]
HEADINGS = ("N", "NE", "E", "SE", "S", "SW", "W", "NW")


def heading_for_yaw(yaw: float) -> str:
    index = (math.floor((yaw + 22.5) / 45.0) + 4) % 8
    return HEADINGS[index]


class DirectionHudTests(unittest.TestCase):
    def test_eight_cardinal_and_intercardinal_directions(self):
        expected = {
            180: "N", -135: "NE", -90: "E", -45: "SE",
            0: "S", 45: "SW", 90: "W", 135: "NW",
        }
        for yaw, heading in expected.items():
            with self.subTest(yaw=yaw):
                self.assertEqual(heading_for_yaw(yaw), heading)

    def test_wraparound_and_boundary_stability(self):
        self.assertEqual(heading_for_yaw(360), "S")
        self.assertEqual(heading_for_yaw(-360), "S")
        self.assertEqual(heading_for_yaw(180), "N")
        self.assertEqual(heading_for_yaw(-180), "N")
        self.assertEqual(heading_for_yaw(22.49), "S")
        self.assertEqual(heading_for_yaw(22.5), "SW")

    def test_all_modern_adapters_register_and_render_direction(self):
        for version in ("1.21.8", "1.21.9", "1.21.10", "1.21.11"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures.java").read_text()
            client = (base / "EmberFabricClient.java").read_text()
            editor = (base / "EmberHudEditorScreen.java").read_text()
            with self.subTest(version=version):
                self.assertIn('"direction", "Direction HUD"', features)
                self.assertIn('EmberFeatures.enabled("direction", window)', client)
                self.assertIn('"FACING  "', client)
                self.assertIn('"direction", "DIRECTION HUD"', editor)

    def test_all_26x_adapters_register_render_and_expose_direction(self):
        for version in ("26.1.2", "26.2", "26.3"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures26.java").read_text()
            client = (base / "EmberFabricClient26.java").read_text()
            screen = (base / "EmberClickScreen26.java").read_text()
            with self.subTest(version=version):
                self.assertIn('"direction", "Direction HUD"', features)
                self.assertIn('EmberFeatures26.enabled("direction")', client)
                self.assertIn('"FACING  "', client)
                self.assertIn('for (EmberFeatures26.Feature feature : EmberFeatures26.all())', screen)
                self.assertIn('addFeatureButton(feature,', screen)


    def test_26x_armor_hud_is_registered_rendered_and_in_clickgui(self):
        for version in ("26.1.2", "26.2", "26.3"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures26.java").read_text()
            client = (base / "EmberFabricClient26.java").read_text()
            screen = (base / "EmberClickScreen26.java").read_text()
            with self.subTest(version=version):
                self.assertIn('"armor", "Armor Status"', features)
                self.assertIn('EmberFeatures26.enabled("armor")', client)
                self.assertIn('getItemBySlot(equipmentSlot)', client)
                self.assertIn('EquipmentSlot.HEAD', client)
                self.assertIn('for (EmberFeatures26.Feature feature : EmberFeatures26.all())', screen)


    def test_held_item_and_attack_cooldown_hud_is_integrated(self):
        for version in ("1.21.8", "1.21.9", "1.21.10", "1.21.11"):
            source = (ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric/EmberFabricClient.java").read_text()
            with self.subTest(version=version):
                self.assertIn("getMainHandStack()", source)
                self.assertIn("getAttackCooldownProgress(0.0F)", source)
                self.assertIn('"HELD  " + heldName', source)
        for version in ("26.1.2", "26.2", "26.3"):
            source = (ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric/EmberFabricClient26.java").read_text()
            with self.subTest(version=version):
                self.assertIn("getMainHandItem()", source)
                self.assertIn("getAttackStrengthScale(0.0F)", source)
                self.assertIn('"HELD  " + heldName', source)


    def test_dimension_hud_is_registered_and_rendered_on_all_modern_adapters(self):
        for version in ("1.21.8", "1.21.9", "1.21.10", "1.21.11"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures.java").read_text()
            client = (base / "EmberFabricClient.java").read_text()
            with self.subTest(version=version):
                self.assertIn('"dimension", "Dimension HUD"', features)
                self.assertIn('enabled("dimension", window)', client)
                self.assertIn('getRegistryKey().getValue().toString()', client)
                self.assertIn('getBiome(client.player.getBlockPos())', client)
        for version in ("26.1.2", "26.2", "26.3"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures26.java").read_text()
            client = (base / "EmberFabricClient26.java").read_text()
            with self.subTest(version=version):
                self.assertIn('"dimension", "Dimension HUD"', features)
                self.assertIn('enabled("dimension")', client)
                self.assertIn('dimension().toString()', client)
                self.assertIn('getBiome(client.player.blockPosition())', client)
                self.assertIn('.unwrapKey().map(Object::toString)', client)


    def test_forge_189_world_info_hud_is_toggleable_and_persisted(self):
        base = ROOT / "legacy/1.8.9/src/main/java/dev/emberclient/legacy"
        client = (base / "EmberLegacy189.java").read_text()
        gui = (base / "EmberLegacyGui.java").read_text()
        self.assertIn("worldInfoEnabled", client)
        self.assertIn("getDimensionName()", client)
        self.assertIn("getBiomeGenForCoords", client)
        self.assertIn('"  world_info:\\n    enabled: " + worldInfoEnabled', client)
        self.assertIn("World Info:", gui)


    def test_memory_monitor_is_registered_and_rendered_on_all_fabric_versions(self):
        for version in ("1.21.8", "1.21.9", "1.21.10", "1.21.11"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures.java").read_text()
            client = (base / "EmberFabricClient.java").read_text()
            screen = (base / "EmberClickScreen.java").read_text()
            with self.subTest(version=version):
                self.assertIn('"memory", "Memory Monitor"', features)
                self.assertIn('enabled("memory", window)', client)
                self.assertIn('runtime.maxMemory()', client)
        for version in ("26.1.2", "26.2", "26.3"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures26.java").read_text()
            client = (base / "EmberFabricClient26.java").read_text()
            screen = (base / "EmberClickScreen26.java").read_text()
            with self.subTest(version=version):
                self.assertIn('"memory", "Memory Monitor"', features)
                self.assertIn('enabled("memory")', client)
                self.assertIn('runtime.maxMemory()', client)
                self.assertIn('"memory", "Memory Monitor", "INFO", "Shows Java heap usage.", 0,', features)
                self.assertIn('for (EmberFeatures26.Feature feature : EmberFeatures26.all())', screen)

    def test_legacy_adapter_registers_and_renders_direction(self):
        base = ROOT / "legacy/1.8.9/src/main/java/dev/emberclient/legacy"
        client = (base / "EmberLegacy189.java").read_text()
        gui = (base / "EmberLegacyGui.java").read_text()
        command = (base / "EmberLegacyCommand.java").read_text()
        self.assertIn("Keyboard.KEY_F5", client)
        self.assertIn('"FACING  "', client)
        self.assertIn("directionEnabled", gui)
        self.assertIn('"direction".equalsIgnoreCase(args[0])', command)



    def test_26x_clickgui_has_category_navigation_and_descriptive_module_metadata(self):
        for version in ("26.1.2", "26.2", "26.3"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            features = (base / "EmberFeatures26.java").read_text()
            screen = (base / "EmberClickScreen26.java").read_text()
            with self.subTest(version=version):
                self.assertIn('final String category;', features)
                self.assertIn('final String description;', features)
                self.assertIn('"HUD"', features)
                self.assertIn('"INFO"', features)
                self.assertIn('"MINIGAME"', features)
                self.assertIn('"ACCESSIBILITY"', features)
                self.assertIn('CATEGORIES = {"ALL", "HUD", "INFO", "MINIGAME", "ACCESSIBILITY"}', screen)
                self.assertIn('selectedCategory.equals("ALL")', screen)
                self.assertIn('feature.category.equals(selectedCategory)', screen)
                self.assertIn('rebuildCategoryWidgets()', screen)



    def test_bedwars_unknown_scoreboard_diagnostics_are_exposed_to_users(self):
        parser = (ROOT / "common/src/main/java/dev/emberclient/core/minigame/BedWarsScoreboardParser.java").read_text()
        parser_test = (ROOT / "common/src/test/java/dev/emberclient/core/minigame/BedWarsScoreboardParserTest.java").read_text()
        self.assertIn("List<String> diagnostics", parser)
        self.assertIn("Match phase is unknown", parser)
        self.assertIn("No valid match timer was detected.", parser)
        self.assertIn("snapshot.diagnostics()", parser_test)
        for version in ("1.21.8", "1.21.9", "1.21.10", "1.21.11"):
            source = (ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric/EmberFabricClient.java").read_text()
            with self.subTest(version=version):
                self.assertIn("state.diagnostics()", source)
                self.assertIn("for (String diagnostic : state.diagnostics())", source)


    def test_compass_tick_strip_is_rendered_on_all_modern_adapters(self):
        for version in ("1.21.8", "1.21.9", "1.21.10", "1.21.11"):
            source = (ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric/EmberFabricClient.java").read_text()
            with self.subTest(version=version):
                self.assertIn("CompassMath.tick(yaw, tick)", source)
                self.assertIn("for (int tick = -3; tick <= 4; tick++)", source)
                self.assertIn("directionPosition.x() + 98", source)
                self.assertIn("y += 25;", source)
        for version in ("26.1.2", "26.2", "26.3"):
            source = (ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric/EmberFabricClient26.java").read_text()
            with self.subTest(version=version):
                self.assertIn("CompassMath.tick(yaw, tick)", source)
                self.assertIn("for (int tick = -3; tick <= 4; tick++)", source)
                self.assertIn("position.x() + 98", source)
                self.assertIn("y += 25;", source)


    def test_hud_editor_exposes_and_persists_all_added_information_elements(self):
        layout = (ROOT / "fabric/1.21.8/src/main/java/dev/emberclient/fabric/EmberHudLayout.java").read_text()
        editor = (ROOT / "fabric/1.21.8/src/main/java/dev/emberclient/fabric/EmberHudEditorScreen.java").read_text()
        for element in ("direction", "dimension", "memory"):
            with self.subTest(element=element):
                self.assertIn('"'+element+'"', layout)
                self.assertIn('new Element("'+element+'"', editor)


    def test_information_hud_editor_parity_and_position_allowlist_on_121x(self):
        for version in ("1.21.8", "1.21.9", "1.21.10", "1.21.11"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            layout = (base / "EmberHudLayout.java").read_text()
            editor = (base / "EmberHudEditorScreen.java").read_text()
            for element in ("direction", "dimension", "memory"):
                with self.subTest(version=version, element=element):
                    self.assertIn('"'+element+'"', layout)
                    self.assertIn('new Element("'+element+'"', editor)
            if version != "1.21.8":
                self.assertIn("(width - 196) / 2", editor)
                self.assertIn("width - 228", editor)
                self.assertIn("width - 184", editor)


    def test_26x_information_hud_editor_is_draggable_persistent_and_connected(self):
        for version in ("26.1.2", "26.2", "26.3"):
            base = ROOT / "fabric" / version / "src/main/java/dev/emberclient/fabric"
            editor_path = base / "EmberHudEditorScreen26.java"
            layout_path = base / "EmberHudLayout26.java"
            client_path = base / "EmberFabricClient26.java"
            editor = editor_path.read_text()
            layout = layout_path.read_text()
            client = client_path.read_text()
            with self.subTest(version=version):
                for element in ("direction", "dimension", "memory"):
                    self.assertIn('new Element("' + element + '"', editor)
                    self.assertIn('"' + element + '"', layout)
                    self.assertIn('EmberHudLayout26.get("' + element + '"', client)
                self.assertIn("mouseClicked(double mouseX, double mouseY, int button)", editor)
                self.assertIn("mouseDragged(double mouseX, double mouseY", editor)
                self.assertIn("mouseReleased(double mouseX, double mouseY, int button)", editor)
                self.assertIn("EmberHudLayout26.save()", editor)
                self.assertIn("(width - 196) / 2", editor)
                self.assertIn('case "hud" ->', client)
                self.assertIn("new EmberHudEditorScreen26()", client)
                self.assertIn("EmberHudLayout26.load()", client)


if __name__ == "__main__":
    unittest.main()

"""Validate EMBER's private-lab YAML configuration and safe defaults."""
from pathlib import Path
import unittest

import yaml

ROOT = Path(__file__).resolve().parents[1]


class LabConfigTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        with (ROOT / "ember-lab.yml").open(encoding="utf-8") as stream:
            cls.config = yaml.safe_load(stream)

    def test_schema_version_and_safe_default(self):
        self.assertEqual(self.config["version"], 1)
        lab = self.config["lab"]
        self.assertFalse(lab["enabled"])
        self.assertEqual(lab["mode"], "observe")

    def test_only_local_hosts_are_allowlisted_by_default(self):
        hosts = self.config["lab"]["allowlisted_hosts"]
        self.assertTrue(hosts)
        self.assertTrue(set(hosts).issubset({"localhost", "127.0.0.1"}))

    def test_no_anti_cheat_bypass(self):
        anti_cheat = self.config["lab"]["anti_cheat"]
        self.assertFalse(anti_cheat["bypass"])
        self.assertEqual(anti_cheat["integration"], "disabled")

    def test_simulations_are_opt_in(self):
        simulation = self.config["lab"]["simulation"]
        self.assertFalse(simulation["synthetic_movement"])
        self.assertFalse(simulation["synthetic_input"])
        self.assertEqual(simulation["latency_ms"], 0)
        self.assertEqual(simulation["jitter_ms"], 0)
        self.assertEqual(simulation["packet_loss_percent"], 0)

    def test_telemetry_is_privacy_preserving(self):
        telemetry = self.config["lab"]["telemetry"]
        self.assertFalse(telemetry["include_player_names"])
        self.assertFalse(telemetry["include_chat"])


if __name__ == "__main__":
    unittest.main()

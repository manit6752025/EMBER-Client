import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "scripts" / "summarize-telemetry.py"
SPEC = importlib.util.spec_from_file_location("summarize_telemetry", SCRIPT)
MODULE = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(MODULE)


class TelemetrySummaryTests(unittest.TestCase):
    def test_groups_detections_and_false_positive_reviews(self):
        records = [
            {
                "run_id": "test-1",
                "scenario_id": "legit-sprint",
                "timestamp": "2026-12-06T00:00:00Z",
                "test_account_alias": "lab-a",
                "tick": 1,
                "position": {"x": 0, "y": 64, "z": 0},
                "state": {"on_ground": True, "sprinting": True},
                "detection": {
                    "plugin": "ExampleAC",
                    "rule_id": "movement-speed",
                    "severity": "low",
                    "violation_level": 1.0,
                    "cancelled": False,
                    "false_positive_review": True,
                },
            },
            {
                "run_id": "test-1",
                "scenario_id": "legit-sprint",
                "timestamp": "2026-12-06T00:00:00Z",
                "test_account_alias": "lab-a",
                "tick": 2,
                "position": {"x": 0.2, "y": 64, "z": 0},
                "state": {"on_ground": True, "sprinting": True},
                "detection": {
                    "plugin": "ExampleAC",
                    "rule_id": "movement-speed",
                    "severity": "low",
                    "violation_level": 2.0,
                    "cancelled": True,
                    "false_positive_review": False,
                },
            },
        ]
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "run.jsonl"
            path.write_text("\n".join(json.dumps(item) for item in records), encoding="utf-8")
            report = MODULE.summarize(path)

        self.assertEqual(report["samples"], 2)
        self.assertEqual(report["detections_by_rule"], {"movement-speed": 2})
        self.assertEqual(report["cancelled_by_rule"], {"movement-speed": 1})
        self.assertEqual(report["reviewed_false_positives_by_rule"], {"movement-speed": 1})

    def test_malformed_records_are_reported(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "run.jsonl"
            path.write_text("{not-json}\n[]\n", encoding="utf-8")
            report = MODULE.summarize(path)
        self.assertEqual(report["samples"], 0)
        self.assertEqual(report["malformed_records"], 2)


if __name__ == "__main__":
    unittest.main()

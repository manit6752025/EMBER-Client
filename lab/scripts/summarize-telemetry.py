#!/usr/bin/env python3
"""Summarize local JSONL telemetry from the isolated EMBER Paper lab."""

from __future__ import annotations

import argparse
import json
import sys
from collections import Counter
from pathlib import Path
from typing import Any


def summarize(path: Path) -> dict[str, Any]:
    samples = 0
    malformed = 0
    detections: Counter[str] = Counter()
    cancelled: Counter[str] = Counter()
    reviewed_false_positives: Counter[str] = Counter()
    scenarios: Counter[str] = Counter()

    with path.open("r", encoding="utf-8") as stream:
        for line_number, line in enumerate(stream, start=1):
            if not line.strip():
                continue
            try:
                record = json.loads(line)
            except json.JSONDecodeError as exc:
                malformed += 1
                print(f"line {line_number}: invalid JSON: {exc}", file=sys.stderr)
                continue
            if not isinstance(record, dict):
                malformed += 1
                print(f"line {line_number}: record must be an object", file=sys.stderr)
                continue
            if not all(key in record for key in ("run_id", "scenario_id", "timestamp", "test_account_alias", "tick", "position", "state")):
                malformed += 1
                print(f"line {line_number}: missing required telemetry fields", file=sys.stderr)
                continue

            samples += 1
            scenarios[str(record["scenario_id"])] += 1
            detection = record.get("detection")
            if not isinstance(detection, dict) or not detection.get("rule_id"):
                continue
            rule = str(detection["rule_id"])
            detections[rule] += 1
            if detection.get("cancelled") is True:
                cancelled[rule] += 1
            if detection.get("false_positive_review") is True:
                reviewed_false_positives[rule] += 1

    return {
        "samples": samples,
        "malformed_records": malformed,
        "scenarios": dict(sorted(scenarios.items())),
        "detections_by_rule": dict(sorted(detections.items())),
        "cancelled_by_rule": dict(sorted(cancelled.items())),
        "reviewed_false_positives_by_rule": dict(sorted(reviewed_false_positives.items())),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("input", type=Path, help="JSONL telemetry file")
    args = parser.parse_args()
    if not args.input.is_file():
        parser.error(f"not a file: {args.input}")
    report = summarize(args.input)
    print(json.dumps(report, indent=2, sort_keys=True))
    return 1 if report["malformed_records"] else 0


if __name__ == "__main__":
    raise SystemExit(main())

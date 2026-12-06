# Private lab telemetry

The lab records only synthetic scenarios and explicitly whitelisted test-account aliases. Do not collect public-player telemetry, account identifiers, chat content or authentication secrets.

Each JSONL line should follow `movement-sample.schema.json`. A scenario should include a short description, expected legitimate behavior, server build, anti-cheat plugin/version, and the operator's false-positive assessment.

Summarize a run locally:

```bash
python3 lab/scripts/summarize-telemetry.py path/to/run.jsonl
```

The report counts samples and detections by rule, cancellation events and reviewed false positives. It does not modify server state or attempt to influence anti-cheat behavior.

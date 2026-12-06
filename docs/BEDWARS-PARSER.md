# BedWars visible-state parser

EMBER's first BedWars data layer is deliberately conservative: it consumes only scoreboard/chat strings already rendered to the local player. It does not inspect server internals, hidden entities, network packets or other players' private state.

The shared-core `BedWarsScoreboardParser` currently extracts:
- match phase when a recognizable visible phrase is present;
- a visible mm:ss timer;
- iron, gold, diamond and emerald counters;
- explicit team bed-alive/destroyed labels;
- normalized lines for diagnostics and parser fixture reproduction.

Unknown layouts remain `UNKNOWN`; absent values remain empty rather than being guessed. Scoreboard formats vary by server and language, so this generic parser is a foundation, not a claim of universal server compatibility.

## Fixture coverage

JUnit fixtures cover formatting-code removal, resource counts, team bed state, match timer, null/blank lines and unknown scoreboard layouts. Add anonymized visible scoreboard fixtures for each supported server before adding a server-specific template.

## Next integration work

1. Read the active sidebar objective through the version adapter.
2. Feed only its rendered lines into the shared parser.
3. Display the resulting state in the BedWars overlay.
4. Add per-server parser templates and fixture tests.

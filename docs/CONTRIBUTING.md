# Contributing to EMBER

Thanks for helping improve EMBER. Read ROADMAP.md, SECURITY.md and CODE_OF_CONDUCT.md before contributing.

## Development principles
- Keep Minecraft internals in version-specific adapters; shared code remains game-API independent.
- Add tests for parsers, settings, state transitions and config migrations.
- Do not mark a feature complete until tested in the target game version.
- Keep private-lab functionality isolated and visibly labelled.
- Do not copy other clients' code, assets or branding without compatible licensing and permission.

## Pull requests
Include the motivation, target Minecraft/Fabric versions, exact tests run, screenshots for UI changes, known limitations and migration notes. Never include tokens, credentials, private server addresses or personal information in logs or fixtures.
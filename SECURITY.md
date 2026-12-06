# Security Policy

## Supported releases
Security fixes are prioritised for the latest stable release and active development version. Beta builds may contain defects; back up configurations and worlds.

## Reporting
Do not publish exploitable details in a public issue. Use GitHub's **Report a vulnerability** feature for this repository. Include affected versions, impact, reproduction steps and safe proof-of-concept. Never include credentials, session tokens or another person's data.

## Client security principles
- EMBER must not collect or transmit Microsoft/Minecraft credentials.
- Never log session tokens or sensitive chat content.
- Treat imported profiles, plugins and server metadata as untrusted input.
- Verify update downloads and checksums.
- Keep private-lab testing permissioned and isolated.
# Private server and anti-cheat lab

The lab is a private, permissioned Paper server for compatibility validation, detection telemetry, synthetic movement scenarios and false-positive analysis. It is not a public evasion environment.

## Start the isolated Paper server

Requirements: Docker Engine and the Docker Compose plugin.

```bash
cd lab
cp .env.example .env
# Edit .env and set EMBER_LAB_WHITELIST to your own test account.
bash scripts/check-isolation.sh
docker compose up -d
docker compose logs -f ember-paper
```

The server port is explicitly bound to `127.0.0.1:25565`, online authentication and the whitelist are enabled, RCON is disabled, and only four test players are allowed. The server data is stored under `lab/data/` and should not be committed. Stop the lab with `docker compose down`; use `docker compose down -v` only when you intentionally want to discard the lab data volume.

## Anti-cheat plugins

Place trusted, operator-approved plugin JARs in `lab/plugins/` before starting the server. The directory is mounted read-only. Plugin binaries are not downloaded or committed automatically: verify source, release signatures, permissions and exact Paper compatibility before use.

## Test workflow

1. Create a disposable world and take a server configuration snapshot.
2. Use dedicated whitelisted test accounts only.
3. Run documented, legitimate movement/input scenarios.
4. Collect server-side event and performance telemetry.
5. Review detections for false positives and produce a reproducible report.
6. Reset the disposable world between test runs.

Never expose this server publicly with operator credentials or debug endpoints. Do not use the lab to develop public-server anti-cheat bypasses, stealth or concealed automation.


## Simple YAML configuration

Edit `lab/ember-lab.yml` to retain private-lab settings between runs. It is deliberately
disabled by default and only allowlists loopback hosts. The configuration supports
observation, synthetic test inputs, controlled network simulation and privacy-conscious
telemetry. Anti-cheat bypass is not implemented; `anti_cheat.bypass` must remain
`false`. Do not point this harness at public servers or servers without explicit
operator permission.

Validate the configuration and run its regression tests with:

```bash
python -m pip install -r lab/requirements.txt
python -m unittest discover -s lab/tests -v
```

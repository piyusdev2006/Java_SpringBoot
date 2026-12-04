## Current Completed Features

- Cross-platform native libtorrent dependency support: Windows (x86_64 .dll), Linux (x86_64 + aarch64 .so), macOS (arm64 .dylib) via Maven OS profiles; `java.library.path` selected automatically by active OS profile
- Environment-specific configuration: base `application.properties` plus `application-dev.properties` and `application-prod.properties`; all sensitive values sourced from environment variables
- Production database credentials: `RESEARCH_NETWORK_DB_URL`, `RESEARCH_NETWORK_DB_USERNAME`, `RESEARCH_NETWORK_DB_PASSWORD` are required (no defaults); HikariCP connection pool configured; startup validation via `ProductionDatabaseValidator`
- Storage limits and download cleanup/retention policies: `research-network.storage.max-total-bytes`, `max-user-bytes`, `retention-period-days` with env var overrides; `StorageConfig` class; `ProductionDatabaseValidator` ensures required env vars present

Implement one item at a time, in this order unless the live code proves a higher-priority blocker:

1. Add OpenAPI/Swagger documentation.
2. Build the research catalogue and discovery layer.
3. Add users, permissions, tags/categories, provenance, search, and collaboration workflows.

## Known Limitations

- Native libtorrent support is cross-platform via Maven OS profiles (Windows, Linux, macOS); deployment on untested architectures may require profile additions.
- Runtime H2 is file-backed and may require recovery/backup handling.
- Magnet parsing supports hexadecimal and Base32 BTIH forms; magnet extensions beyond these formats remain unsupported.
- Authentication users are provisioned in-memory from configuration; there is no user registration or persistent account repository.
- Basic authentication must be used over TLS when exposed outside a trusted local environment.
- The submission limiter is in-memory and fixed-window; it resets on restart and is not shared across instances.
- Legacy ownerless torrent rows are assigned to the primary account during startup; validate this migration policy before deploying with multi-account data.
- Application startup intentionally fails when `RESEARCH_NETWORK_USERNAME` or `RESEARCH_NETWORK_PASSWORD` is missing.
- Malformed hashes are `400`; unknown registered-resource hashes are `404`; an inactive handle for a still-registered record may still surface as `400` from the engine manager.
- Bean-validation failures return HTTP 400 with `error`, `message`, and a `fieldErrors` map; unreadable JSON bodies still use Spring MVC's default error handling.
- Downloaded files are retained after removal.
- Runtime data and `target/` output should not be committed as source artifacts.
- Do not infer torrent completion solely from database state or file existence; use libtorrent status and verification results.
- The standalone `TorrentFileInspector` remains a console CLI; application lifecycle and recovery use SLF4J.

## Runtime Configuration

Main runtime properties:

```properties
spring.application.name=research-network
research-network.download-dir=./research-downloads
research-network.torrent-file=./gen_signed_20190709_archive.torrent
spring.datasource.url=jdbc:h2:file:./data/research-network-db
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
```

Test properties must use in-memory H2:

```properties
spring.datasource.url=jdbc:h2:mem:research-network-test
research-network.torrent-file=
```

## Validation Commands

Windows PowerShell:

```powershell
.\mvnw.cmd test
```

Git Bash:

```bash
./mvnw test
```

Run a focused test by class or method:

```bash
./mvnw -Dtest=ResearchNetworkApplicationTests test
```

## Post-Feature Update Protocol

After every successful feature:

1. Update `Current Completed Features` in this file.
2. Move the implemented feature out of `Current Remaining Work`.
3. Add the exact test or validation proof.
4. Update [README.md](README.md) progress/status sections.
5. Record any new known limitation discovered during implementation.
6. State the next first unfinished item.

If implementation is blocked:

1. Do not mark the feature complete.
2. Add the blocker to `Known Limitations` or a `Current Blockers` section.
3. State the smallest code/test evidence needed to unblock it.
4. Leave the remaining-work order unchanged unless the live code requires reprioritization.

## Session Snapshot

- Snapshot date: 2026-12-04
- Last verified state: `./mvnw test` passed with 32 tests, 0 failures, and 0 errors
- Current first remaining item: add database credentials and production persistence configuration
- Project vision: keep recovery trustworthy before adding the research catalogue and multi-user sharing layer

## File Updates Checklist

For every feature update, update:

- [PROJECT_MEMORY.md](PROJECT_MEMORY.md): canonical progress, remaining work, snapshot date
- [README.md](README.md): user-facing status and feature documentation
- Relevant source files: implementation only
- Relevant test files: proof of behavior

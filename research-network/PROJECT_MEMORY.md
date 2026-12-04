# Project Memory: Decentralized Research Sharing Network

> Canonical continuation memory for this repository.
> Use this file before implementing any feature. Keep it accurate after every completed feature.

## Continuation Prompt

The user may open this project in any IDE or LLM and start with:

```text
Continue from where the project previously implemented the features. Read PROJECT_MEMORY.md, sync the current repository state, verify the current milestone, and implement the next remaining feature one at a time.
```

## Mandatory Agent Workflow

Before implementation:

1. Read this file fully.
2. Read [README.md](README.md) and the relevant source files under `src/main/java`.
3. Compare this memory with the live repository. The live code and tests are authoritative if they disagree.
4. Run `./mvnw test` before making changes when the environment supports it.
5. Identify the first unfinished item in `Current Remaining Work`.
6. Implement only one feature or milestone slice.
7. Add focused tests for that slice.
8. Run focused tests, then `./mvnw test`.
9. Update this file and [README.md](README.md) after successful implementation.
10. Report completed work, validation results, and the next remaining item.

Do not mark an item complete based on code alone. A feature is complete only after compilation or tests demonstrate the implemented behavior.

## Project Vision

Build a decentralized research-sharing platform on top of reliable BitTorrent distribution.

Near-term product goal:

- Recover and verify local research files reliably.
- Provide a stable Spring Boot REST API for torrent lifecycle management.
- Reconcile database records with live libtorrent session state.
- Add users, catalogue metadata, search, ownership, permissions, and provenance only after the recovery foundation is dependable.

## Technology

- Java 21 target; Maven compiler currently compiles with `--release 21`
- Spring Boot 4.1.2
- Spring Web and Jakarta Validation
- Spring Data JPA
- H2 file database for runtime
- H2 in-memory database for tests
- libtorrent4j 2.1.0-39
- Windows native libtorrent runtime
- Maven Wrapper

## Architecture

```text
HTTP Controller
    -> TorrentEngineService
    -> TorrentEngineManager
    -> libtorrent4j SessionManager

TorrentEngineService
    -> TorrentRecordRepository
    -> H2 database

libtorrent4j
    -> configured download directory
```

Key classes:

- `controller/TorrentController.java`: REST torrent endpoints
- `controller/HealthController.java`: health endpoint
- `controller/ApiExceptionHandler.java`: HTTP error mapping
- `service/TorrentEngineService.java`: validation, persistence coordination, recovery
- `engine/TorrentEngineManager.java`: native torrent engine, status, lifecycle
- `entity/TorrentRecord.java`: persisted torrent metadata
- `repository/TorrentRecordRepository.java`: JPA repository
- `util/TorrentFileInspector.java`: local `.torrent` info-hash inspector
- `dto/TorrentDownloadRequest.java`: magnet-link request DTO

## Current Completed Features

- Spring Boot project foundation
- Java 21 and Maven configuration
- Health and torrent REST endpoints
- libtorrent4j Windows native integration
- Engine and DHT startup/shutdown
- Magnet-link validation for 40-character hexadecimal and 32-character Base32 BTIH hashes
- Case-insensitive BTIH parsing with `xt` accepted in different magnet query-parameter positions
- Torrent download registration
- Duplicate torrent registration protection
- H2/JPA persistent torrent registry
- Torrent startup recovery
- Local `.torrent` metadata loading
- Local and persisted info-hash matching
- Duplicate active-session protection
- Idempotent magnet and local-metadata recovery behavior
- Torrent status, pause, resume, remove, and list operations
- `createdAt` initialization for new torrent records
- Local piece verification with complete, missing, partial, and corrupted fixture scenarios
- `CHECKING` status mapping
- `verifiedPieceCount` and `pieceCount` status fields
- In-memory H2 test configuration
- Live libtorrent metadata integration test
- Controller tests for accepted download requests and blank-input validation
- Service tests for registration, duplicates, malformed magnets, unknown torrents, lifecycle delegation, and startup restoration
- JPA-to-engine integration coverage for persisted torrent reload and idempotent recovery
- True two-context restart test using temporary file-backed H2 and local torrent metadata
- Dedicated not-found exception and HTTP 404 responses for unknown torrent lookup and lifecycle operations
- Cross-platform native libtorrent dependency support: Windows (x86_64 .dll), Linux (x86_64 + aarch64 .so), macOS (arm64 .dylib) via Maven OS profiles; `java.library.path` selected automatically by active OS profile
- Environment-specific configuration: base `application.properties` plus `application-dev.properties` and `application-prod.properties`; all sensitive values sourced from environment variables
- Production database credentials: `RESEARCH_NETWORK_DB_URL`, `RESEARCH_NETWORK_DB_USERNAME`, `RESEARCH_NETWORK_DB_PASSWORD` are required (no defaults); HikariCP connection pool configured; startup validation via `ProductionDatabaseValidator`
- Dedicated conflict exception and HTTP 409 for duplicate torrent registration
- Structured HTTP 400 response for bean-validation failures with per-field messages
- SLF4J logging for engine lifecycle and recovery events, including torrent info hash and exception details
- Stateless HTTP Basic authentication for `/api/**` except public health
- Environment-provided primary account plus additional configuration-bound users and role-based API access
- HTTP integration test for public health, denied anonymous API access, and multiple authenticated accounts
- Configurable fixed-window limit for torrent submissions per authenticated principal, with HTTP 429 and `Retry-After`
- Integration coverage for requests within and beyond the configured submission limit
- Per-torrent owner persisted with registrations and enforced on list, detail, pause, resume, and removal
- Owner mismatches return 404 to avoid disclosing another account's torrent
- Startup migration assigns legacy ownerless rows to the configured primary account
- Maven test suite currently uses thirty-eight tests

## Current Remaining Work

Implement one item at a time, in this order unless the live code proves a higher-priority blocker:

1. Add storage limits and download cleanup/retention policies.
2. Add OpenAPI/Swagger documentation.
3. Build the research catalogue and discovery layer.
4. Add users, permissions, tags/categories, provenance, search, and collaboration workflows.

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

# Decentralized Research Sharing Network

Research Network is a Java and Spring Boot application exploring decentralized research-file distribution through BitTorrent. It currently provides a REST API for registering magnet links, starting downloads through libtorrent4j, monitoring torrent and engine status, and controlling active torrent sessions. A structured research catalogue and sharing layer are planned on top of this distribution foundation.

The current focus is reliable torrent-session management: a client submits a magnet link, the service starts the download, records the torrent in a local database, attempts to restore registered torrents when the application starts again, and exposes progress information through HTTP endpoints. Reliable metadata recovery, verification of existing files after restart, and end-to-end recovery tests remain in progress.

## Problem Statement

A torrent download normally requires a client application, a running torrent session, a download directory, and a way to monitor or control the transfer. That makes it difficult for another application or user interface to manage torrent downloads consistently. Research material also commonly depends on centralized repositories, cloud storage, or direct links, which can create availability, cost, and discovery limitations.

The project addresses this problem by providing:

- A REST interface for torrent operations.
- A managed libtorrent4j session running inside Spring Boot.
- Persistent records for registered torrents.
- Automatic restoration of registered torrents after an application restart.
- Status information such as progress, rates, peers, seeds, and completion state.
- A predictable health and error-response surface for API clients.

The longer-term research-sharing problem includes:

- Centralized dependency on one host or platform.
- Distribution bottlenecks for large research files.
- Loss of availability when an original host goes offline.
- Limited peer contribution to distribution capacity.
- Fragmented discovery of research files and their metadata.

## Solution Overview

The application separates HTTP handling, business operations, torrent engine integration, and persistence:

1. `TorrentController` receives REST requests and returns API responses.
2. `TorrentEngineService` validates magnet links, normalizes info hashes, coordinates persistence, and applies torrent lifecycle rules.
3. `TorrentEngineManager` owns the libtorrent4j `SessionManager`, starts the BitTorrent engine and DHT, and translates native torrent status into response data.
4. `TorrentRecordRepository` stores torrent registrations through Spring Data JPA.
5. H2 stores the database on disk, while downloaded content is written to the configured download directory.
6. `ApiExceptionHandler` converts common validation and engine failures into JSON error responses.

The current implementation uses a file-backed H2 database and a Windows libtorrent4j native runtime. This is suitable for local development and prototyping; deployment hardening, broader platform support, and the research catalogue remain future work.

### High-level architecture

```text
Client / REST API Consumer
          |
          v
Spring Boot REST Controllers
          |
          v
TorrentEngineService
          |
          +---------------------> TorrentRecordRepository
          |                        (H2 database)
          v
TorrentEngineManager
          |
          v
libtorrent4j SessionManager
          |
          +---- DHT / peer discovery
          +---- Peer-to-peer data transfer
          |
          v
Configured download directory
```

## Current Features

### Application and engine

- Spring Boot application targeting Java 21.
- libtorrent4j `2.1.0-39` integration.
- BitTorrent session startup and clean shutdown.
- DHT startup for peer discovery.
- Automatic extraction of platform-specific native libtorrent libraries during the Maven build (Windows, Linux, macOS).
- Environment-specific configuration via Spring profiles: base `application.properties`, `application-dev.properties` (development), `application-prod.properties` (production); sensitive values sourced from environment variables.
- Configurable download directory.
- File-backed H2 database for torrent registrations.

### Torrent lifecycle

- Submit a magnet link for download.
- Validate magnet links containing either a 40-character hexadecimal or 32-character Base32 BTIH info hash; the `xt` parameter may appear in any query position.
- Avoid registering the same info hash more than once.
- Persist torrent metadata after accepting a new download.
- Restore persisted torrent registrations during application startup.
- Inspect a local `.torrent` file and report its calculated info hash through the `TorrentFileInspector` utility.
- Read one torrent's current status.
- List all registered torrents.
- Pause an active torrent.
- Resume an active torrent.
- Remove a torrent from the active session and registry without intentionally deleting downloaded files.

### Status information

The torrent status response can include:

- Info hash and torrent name.
- Torrent engine state.
- Completion percentage.
- Downloaded and total bytes.
- Download and upload rates.
- Connected peers and seeds.
- Seeding and finished flags.
- Metadata availability.
- A distinct `CHECKING` status while libtorrent checks files or resume data.
- A simplified status such as `WAITING_FOR_METADATA`, `DOWNLOADING`, or `COMPLETED`.
- Native verification metrics including `verifiedPieceCount` and `pieceCount`.

## API Reference

The application runs with the default Spring Boot HTTP port unless another port is configured.

### Health check

```http
GET /api/health
```

Example response:

```json
{
  "status": "UP",
  "application": "Research Network"
}
```

### BitTorrent engine status

```http
GET /api/torrent/status
```

Returns engine-running and DHT information, including current aggregate upload/download rates and DHT node count.

### Register and start a torrent

```http
POST /api/torrents
Content-Type: application/json
```

Request body:

```json
{
  "magnetLink": "magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567&dn=example"
}
```

The endpoint returns HTTP `202 Accepted` when the request is accepted. The response includes the normalized info hash, download directory, a message, and the status URL.

### List registered torrents

```http
GET /api/torrents
```

Returns the number of registered torrents and a map of torrent statuses. A persisted torrent that is not currently available in the active native session is represented as `PENDING_OR_UNAVAILABLE`.

### Read one torrent

```http
GET /api/torrents/{infoHash}
```

Returns the current libtorrent status for the registered torrent.

### Pause a torrent

```http
POST /api/torrents/{infoHash}/pause
```

### Resume a torrent

```http
POST /api/torrents/{infoHash}/resume
```

### Remove a torrent

```http
DELETE /api/torrents/{infoHash}
```

The torrent is removed from the active session and the database registry. Downloaded files are retained by the current implementation.

### Error responses

Invalid arguments are returned as HTTP `400 Bad Request` with a response similar to:

```json
{
  "error": "Bad Request",
  "message": "..."
}
```

Engine availability failures are returned as HTTP `503 Service Unavailable`.

## Project Structure

```text
research-network/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── README.md
├── data/                             File-backed H2 database files
├── research-downloads/               Downloaded torrent content
├── src/
│   ├── main/
│   │   ├── java/com/researchnet/researchnetwork/
│   │   │   ├── ResearchNetworkApplication.java
│   │   │   ├── controller/
│   │   │   │   ├── ApiExceptionHandler.java
│   │   │   │   ├── HealthController.java
│   │   │   │   └── TorrentController.java
│   │   │   ├── dto/
│   │   │   │   └── TorrentDownloadRequest.java
│   │   │   ├── engine/
│   │   │   │   └── TorrentEngineManager.java
│   │   │   ├── entity/
│   │   │   │   └── TorrentRecord.java
│   │   │   ├── repository/
│   │   │   │   └── TorrentRecordRepository.java
│   │   │   ├── service/
│   │   │   │   └── TorrentEngineService.java
│   │   │   ├── torrent/                Reserved package for torrent-specific components
│   │   │   └── util/
│   │   │       └── TorrentFileInspector.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── static/
│   │       └── templates/
│   └── test/
│       └── java/com/researchnet/researchnetwork/
│           └── ResearchNetworkApplicationTests.java
└── target/                            Maven build output; do not edit manually
```

The `data/` and `research-downloads/` directories are runtime data locations. They should be treated as application state rather than source code.

## Configuration

The main configuration is in `src/main/resources/application.properties`:

```properties
spring.application.name=research-network
research-network.download-dir=./research-downloads
spring.datasource.url=jdbc:h2:file:./data/research-network-db
spring.jpa.hibernate.ddl-auto=update
spring.jpa.open-in-view=false
research-network.security.username=${RESEARCH_NETWORK_USERNAME:}
research-network.security.password=${RESEARCH_NETWORK_PASSWORD:}
research-network.security.rate-limit.max-submissions-per-window=${RESEARCH_NETWORK_MAX_SUBMISSIONS_PER_WINDOW:10}
research-network.security.rate-limit.window-seconds=${RESEARCH_NETWORK_RATE_LIMIT_WINDOW_SECONDS:60}
```

The download directory can be changed with the `research-network.download-dir` property. The database is currently persisted to a local H2 file using the default `sa` user with no password, which is appropriate only for local development.

## API Security

`GET /api/health` is public. All other `/api/**` routes require HTTP Basic authentication with the `RESEARCH_USER` role. Configure a username and password through `RESEARCH_NETWORK_USERNAME` and `RESEARCH_NETWORK_PASSWORD`; the application fails at startup if either value is missing. Do not commit credentials. Use TLS whenever credentials travel over an untrusted network.

The primary account uses `RESEARCH_NETWORK_USERNAME` and `RESEARCH_NETWORK_PASSWORD`. Additional accounts can be provisioned through configuration keys such as `research-network.security.users[alice]`, with passwords supplied by deployment configuration or a secret manager. Accounts are held in memory; there is no public registration endpoint or persistent user table. Each torrent record is associated with its creating username; list/detail and lifecycle operations are owner-scoped. Legacy ownerless rows are assigned to the primary account during startup recovery. Torrent submissions are limited per authenticated username using a fixed window; defaults are 10 submissions per 60 seconds. Exceeding the limit returns HTTP `429 Too Many Requests` and a `Retry-After` header. Configure `RESEARCH_NETWORK_MAX_SUBMISSIONS_PER_WINDOW` and `RESEARCH_NETWORK_RATE_LIMIT_WINDOW_SECONDS` to adjust the limit. The in-memory limiter resets on application restart and is not shared across instances.

## Requirements

- Java 21 or a compatible newer Java runtime.
- Native libtorrent runtime for your platform: Windows (x86_64), Linux (x86_64 or aarch64), or macOS (arm64).
- Maven Wrapper included in the repository.
- Network access for resolving dependencies and for BitTorrent peer discovery/downloads.
- A valid magnet link containing a 40-character hexadecimal or 32-character Base32 BTIH info hash.

## Running the Application

From the project root on Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

The build extracts the native libtorrent library into `target/native-extracted`. The Maven Surefire configuration also points tests at this native library location.

After startup, verify the service with:

```powershell
Invoke-RestMethod http://localhost:8080/api/health
$credential = Get-Credential
Invoke-RestMethod http://localhost:8080/api/torrent/status `
  -Authentication Basic `
  -Credential $credential
```

Set `RESEARCH_NETWORK_USERNAME` and `RESEARCH_NETWORK_PASSWORD` in the process environment before starting the application.

To submit a torrent from PowerShell:

```powershell
$body = @{
    magnetLink = 'magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567'
} | ConvertTo-Json

Invoke-RestMethod `
    -Method Post `
    -Uri http://localhost:8080/api/torrents `
    -ContentType 'application/json' `
  -Authentication Basic `
  -Credential $credential `
    -Body $body
```

Use a real magnet link when performing an actual download. The example hash is only a request-shape example.

## Building and Testing

Run the test suite with:

```powershell
.\mvnw.cmd test
```

The current automated tests verify that the Spring application context starts successfully, that new records initialize `createdAt`, that the repository's local `.torrent` fixture loads into the live libtorrent session, and that complete, missing, partial, and corrupted file fixtures produce the expected completion outcomes. Controller and service tests cover accepted and invalid requests, duplicate registration, unknown torrents, lifecycle delegation, and startup restoration. Tests use an in-memory H2 database so they do not mutate runtime data.

## Recovery Work In Progress

The service restores a persisted record from a configured local `.torrent` file when that file's info hash matches the record. Records without matching local metadata continue through magnet recovery. The live engine checks existing files, and integration tests verify complete, missing, partial, and corrupted file outcomes using temporary copies of the small research archive fixture.

A restored magnet without immediately available peer metadata may still remain in a state such as:

```text
torrentState: DOWNLOADING_METADATA
name: ""
totalBytes: 0
connectedPeers: 0
metadataAvailable: false
```

The repository includes `gen_signed_20190709_archive.torrent` and `TorrentFileInspector`. Tests load the local metadata into the live session and verify its info hash. File verification is performed by libtorrent; the database and mere file existence are not treated as proof of completion.

The application must not mark a torrent completed solely because a database row says it was completed, a file exists, or an earlier response reported 100 percent. Completion should be based on the live engine after metadata and piece checking.

## Progress Status

### Completed

- Spring Boot project setup and Java 21 configuration.
- REST API skeleton and health endpoint.
- libtorrent4j dependency and Windows native library extraction.
- BitTorrent engine and DHT lifecycle management.
- Magnet-link and info-hash validation.
- Torrent download registration and duplicate detection.
- Persistent torrent registry using Spring Data JPA and H2.
- Startup restoration of persisted torrents.
- Torrent listing, detail status, pause, resume, and removal operations.
- Central handling for common bad-request and engine-availability errors.
- Successful Maven test execution with context-load and `createdAt` regression coverage.
- `TorrentRecord.createdAt` is now initialized for new records and covered by an automated test.
- Configurable local `.torrent` metadata loading during startup recovery.
- Info-hash validation between local metadata and the persisted torrent record.
- Duplicate active-session protection for local metadata recovery.
- Explicit `CHECKING` status mapping for libtorrent file or resume-data checks.
- Idempotent startup recovery for both local metadata and magnet fallback paths.
- Live integration coverage for loading the repository `.torrent` fixture.
- Native verified-piece count and total-piece count exposed in torrent status.
- Complete, missing, partial, and corrupted existing-file verification tests.
- Cross-platform native libtorrent support: Windows (x86_64 .dll), Linux (x86_64 + aarch64 .so), macOS (arm64 .dylib) via Maven OS profiles; `java.library.path` selected automatically by the active OS profile.
- Controller tests for accepted download requests and blank-input validation.
- Service tests for new/duplicate registration, malformed magnet links, unknown torrents, pause/resume/remove delegation, and startup restoration.
- Persistence-to-engine integration test for reloading a saved torrent and repeating recovery idempotently.
- Two-context restart integration test using temporary file-backed H2 and local torrent metadata.
- Unknown torrent detail, pause, resume, and delete requests return HTTP 404.
- Duplicate torrent registration returns HTTP 409 and does not issue another engine download.
- Magnet links with Base32 BTIH are normalized to the same lowercase hexadecimal hash used for storage and status lookups.
- Bean-validation failures return HTTP 400 with `error`, `message`, and field-keyed `fieldErrors`.
- Engine lifecycle and torrent-recovery events use SLF4J logging; the standalone metadata inspector prints its CLI results to standard output.
- HTTP Basic protects torrent endpoints; `/api/health` remains public.
- Additional named accounts can be provisioned through configuration and authenticate independently.
- Authenticated torrent submissions are rate limited with configurable per-user fixed windows and HTTP 429 responses.
- Torrent records store an owner; list/detail/pause/resume/remove only operate on that owner's records.
- Legacy ownerless records are assigned to the configured primary account during startup recovery.
- Large ISO files under `research-downloads/` are excluded from Git; small metadata fixtures required by tests remain included.
- Security integration coverage verifies anonymous rejection and authenticated access.
- Security integration coverage verifies allowed submissions and 429 on the first request above the configured limit.
- Security integration coverage verifies cross-account 404 responses and owner-filtered lists.
- Full Maven suite: 32 tests passing, 0 failures, 0 errors (2026-12-04).

### Remaining Work

The following items should be completed before treating the service as production-ready:

1. Add database credentials and production persistence configuration.
2. Add storage limits and download cleanup or retention policies.
3. Add API documentation, such as OpenAPI/Swagger, and a client-facing usage guide.
4. Build the planned research-sharing layer with catalogue metadata, search, tags, ownership, permissions, and provenance after recovery is dependable.

## Known Limitations

- Accounts are provisioned in memory; self-service registration and durable account storage are not implemented.
- Legacy ownerless records are assigned to the configured primary account at startup; review this migration policy before adding independent users to an existing deployment.
- Rate limits are in-memory fixed windows and reset on process restart; they are not coordinated across multiple application instances.
- Downloaded files are retained after a torrent is removed.
- The accepted magnet-link parser is intentionally narrow.
- Unreadable JSON bodies still use Spring MVC's default error response; only bean-validation failures have the standardized response shape.
- The test suite has minimal behavioral coverage.
- H2 and the default database credentials are not suitable for production deployment.
- Runtime data and generated build output should not be committed as source artifacts.

## Next Recommended Milestone

The next milestone should focus on production persistence:

1. Add database credentials and production persistence configuration.
2. Add storage limits and download cleanup or retention policies.

Once that milestone is complete, the service will be ready for OpenAPI documentation and the research catalogue layer.

## Project Vision

The long-term vision is a platform where researchers and communities can publish structured information about research resources and distribute large files through a peer-to-peer network. The BitTorrent engine is the distribution foundation; the future research-sharing layer will provide resource descriptions, discovery, ownership, access rules, and collaboration workflows.

The immediate priority is dependable metadata loading, existing-file verification, and restart recovery. Product features such as users, permissions, catalogue search, and collaboration should follow after that foundation is proven.

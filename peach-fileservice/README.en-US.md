# peach-fileservice

English | [中文](README.md)

Last updated: 2026-08-12
Runtime baseline: Java 21, Spring Boot 3.5.4, Spring Cloud 2025.0.0

## Purpose

`peach-fileservice` is the file-domain service. It coordinates file records, object references, upload sessions, and object-storage calls through `MultiZoneStorage` from `peach-store-starter`.

It provides internal file management APIs, internal storage administration APIs, external service-to-service file APIs, `FileFeignClient`, and cleanup jobs for expired deleted files and upload sessions.

It does not provide vendor SDK abstraction, business authorization, cross-organization isolation, download auditing, CDN invalidation, content review, virus-scanning integration, or distributed transactions between the database and object storage.

## API boundaries

Internal APIs are management or local service APIs:

| Controller | Prefix | Responsibility |
| --- | --- | --- |
| `FileController` | `/file/internal` | Upload, pre-check, detail, download URL, page query, logical delete, restore |
| `FileMultipartController` | `/file/internal/multipart` | Multipart init, part URL, complete, abort |
| `FileToolController` | `/file/internal/tools` | Internal file utilities |
| `CloudStorageInstanceController` | `/file/internal/storage/instance` | Storage instance configuration. Detail and enabled-list reads cache views by organization and catalog revision, omitting access keys, secrets and raw provider options. Writes advance the V9 revision in the same transaction. Old entries expire by TTL. Browsing checks the current instance directly in the database. |
| `CloudStorageBrowserController` | `/file/internal/storage/browser` | Object browsing and object operations |
| `HealthController` | `/file/health` | Health check |

External APIs are stable service-to-service contracts under `/file/external` and are mirrored by `FileFeignClient`:

| Method | Path | Feign method | Description |
| --- | --- | --- | --- |
| `POST` | `/file/external/upload` | `upload` | Upload a business file and calculate SHA-256 on the server |
| `POST` | `/file/external/tools/sha256` | `sha256` | Calculate a digest without storing the object |
| `GET` | `/file/external/{fileId}` | `detail` | Return storage-redacted file details |
| `GET` | `/file/external/{fileId}/url` | `getUrl` | Return a temporary download URL |
| `DELETE` | `/file/external/{fileId}` | `delete` | Logically delete by business file ID |

External APIs never accept bucket names, object keys, local paths, target paths, source directories, or caller-machine paths.

## Module structure

```text
peach-fileservice/
├── peach-fileservice-common/
├── peach-fileservice-entity/
├── peach-fileservice-service/
├── peach-fileservice-rest/
├── peach-fileservice-openfeign-external/
├── peach-fileservice-launch/
├── pom.xml
├── README.md
└── README.en-US.md
```

## Configuration

`FileDomainProperties` binds `peach.file`:

| Property | Default | Description |
| --- | --- | --- |
| `peach.file.default-provider` | Not declared | Default storage provider |
| `peach.file.object-key-prefix` | `files` | Generated object-key prefix |
| `peach.file.retention-days` | `30` | Logical-delete retention days |
| `peach.file.download-url-expire-seconds` | `3600` | Download URL lifetime |
| `peach.file.part-url-expire-seconds` | `900` | Multipart part URL lifetime |
| `peach.file.upload-session-expire-minutes` | `120` | Upload-session timeout |
| `peach.file.cleanup-enabled` | `true` | Enable deleted-file cleanup |
| `peach.file.cleanup-cron` | `0 0 3 * * ?` | Deleted-file cleanup cron |
| `peach.file.upload-session-cleanup-enabled` | `true` | Enable expired-session cleanup |
| `peach.file.upload-session-cleanup-cron` | `0 0/30 * * * ?` | Session cleanup cron |

## Safety notes

- Protect both `/file/internal/**` and `/file/external/**` with authentication, authorization, and gateway routing.
- External APIs return redacted file data and do not expose bucket, objectKey, or provider internals.
- Presigned URLs are temporary credentials. Do not log, audit, persist, or cache them long-term.
- Storage instance configuration can contain sensitive endpoint or credential data; audit only non-sensitive identifiers.
- Ordinary upload reads full multipart bytes; use multipart direct upload for large files.
- ClamAV classes exist but are not wired into the upload path.

## Build and verification

```bash
node scripts/check-utf8.mjs
git diff --check
mvn -pl peach-fileservice/peach-fileservice-launch -am -DskipTests package -Pdevelopment
```

The Maven command verifies compilation and packaging only. Real provider upload, multipart direct upload, authorization, and cleanup behavior require integration testing.


## Project conventions

- Backend documentation follows the current peach-cloud baseline: Java 21, Spring Boot 3.5.4, Spring Cloud 2025.0.0, and Spring Cloud Alibaba 2025.0.0.0.
- Frontend documentation applies only to peach-cloud-front, which is a separate Vue 3 + Vite + TypeScript project and is not part of the Maven reactor.
- Source, scripts, SQL, and Markdown files must stay UTF-8 without BOM. Do not document generated output such as 	arget/, .flattened-pom.xml, dependency caches, or IDE files as source layout.
- Commands and examples must be verifiable against the current repository. Do not include real secrets, tokens, private keys, production passwords, signed URLs, or complete sensitive payloads.

## Administrative file limits

Standard and object browser uploads are limited to 20 MiB and avatars to 5 MiB. Check gateway and Spring multipart limits at deployment. Multipart sessions are scoped to the uploader and accept at most 10,000 parts per completion request.

Administrative LOCAL and NAS instances use a relative directory such as `documents/reports`. The service places it under the organization ID inside `peach.file.browser-root` (default `./data/peach-browser`). Reserve this root for the service and keep it separate from avatar and business storage. Before upgrading, check existing instances, migrate their files and convert their root paths to relative directories. The service does not move files automatically.

## Concurrency and cleanup

Browsing and uploading hold a storage instance read lock. Updates, enablement changes and deletion use the corresponding write lock within the organization. Acquisition waits up to two seconds. Previously issued download and direct-upload URLs retain their expiry. Content locks use organization, digest and size. Preparing parts takes a session read lock. Completion, cancellation and expiry take a write lock.

Cleanup attempts a write lock per item and rechecks references and retention before changing state on storage confirmation. Contention and failures increment `peach.storage.cleanup.deferred`. Storage operations and database commits are separate. Reconcile remote objects and sessions when outcomes are uncertain.

On a confirmed rollback after upload or multipart initiation, the service attempts to delete the new object or abort the new session. After a multipart merge rolls back, a separate transaction records failure before attempting to remove that session’s object. Use the logged resource ID to reconcile unknown outcomes or failed compensation.

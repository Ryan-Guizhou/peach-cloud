# peach-storage

English | [中文](README.md)

## Purpose

`peach-storage` is a unified storage starter. It exposes `StorageTemplate` to hide differences between local files, OSS, OBS, S3, MinIO, COS, BOS, Ceph, and other providers. It supports upload, download, delete, list, copy, move, presigned URLs, frontend direct upload, and multipart upload.

## Submodules

| Submodule | Responsibility |
| --- | --- |
| `peach-store-autoconfigure` | Core APIs, request/response models, provider SPI, auto-configuration, and defaults |
| `peach-store-starter` | Starter exposed to business modules |
| `peach-store-quickstart` | Minimal LOCAL-provider loop; production modules must not depend on it |

## Core Objects

- `StorageTemplate`: unified business entrypoint.
- `StorageProvider`: runtime storage SPI.
- `StorageProviderFactory`: startup provider creation and validation SPI.
- `StorageProviderRegistry`: provider registration, lookup, and shutdown.
- `StorageProperties`: binds `peach.storage.*`.
- Request objects such as `UploadObjectRequest`, `DownloadObjectRequest`, `PresignedUrlRequest`.
- Response objects such as `UploadResult`, `ObjectInfo`, `ListObjectsResult`.

## Configuration Example

```yaml
peach:
  storage:
    enabled: true
    primary: local
    providers:
      local:
        type: LOCAL
        bucket-name: app-local
        root-path: D:/data/peach-storage
        prefix: dev/app
        domain: http://localhost/files
```

## Usage Example

```java
@Resource
private StorageTemplate storageTemplate;

public UploadResult upload(UploadContent content) {
    return storageTemplate.upload(UploadObjectRequest.builder()
            .objectKey("docs/readme.txt")
            .content(content)
            .contentType(StorageContentType.TEXT_PLAIN_UTF8)
            .build());
}
```

Named provider:

```java
storageTemplate.upload("archive", request);
storageTemplate.download("archive", downloadRequest);
```

Keep `providerName`, `bucketName` and `objectKey` from `UploadResult` and use that location for later download, copy and delete. Call `supports(capability)` before optional operations. `list` returns at most 20 keys per page; follow `continuationToken` with a bounded loop. `batchDelete` reports a success count, so partial success must be checked per object.

`createToken` authorizes one object for 10 MiB and 60 seconds. After the browser upload, `head` the object and check location, size, type and ownership before binding a business record. Multipart upload is initiate, prepare a part URL, real browser PUT, then complete with the provider ETag. Abort on cancel or confirmed failure. A timed-out complete is an unknown result: verify the object before uploading or aborting again. Compensate when the object exists but the business record fails. A database transaction does not roll back object storage.

Runnable sample code is in `peach-store-quickstart`. LOCAL uses a real directory. Cloud providers need an account, bucket and authorization. Do not log signed URLs or direct-upload tokens.

## Provider Extension

Adding a provider requires at least:

- Implement `StorageProvider`.
- Implement `StorageProviderFactory`.
- Register the factory in `META-INF/services/com.peach.storage.spi.StorageProviderFactory`.
- Add type constraints in `StorageType` and validation logic.

**SDK recursive fallback limits:** `StorageProviderSupport.copy/move` recursively enumerates at most 10,000 objects, with up to 1,000 per page. Oversized results, missing pages and stalled continuation tokens fail explicitly; entries outside the source-directory prefix are excluded. A target nested under the source is rejected before listing. Recursive move source deletions use batches of at most 1,000, rejecting partial delete responses rather than reporting success. Cloud copy/delete are not atomic transactions; use a paged job or provider-native migration API for large directories and reconcile partial outcomes.

## Boundaries

- `objectKey` is a business object key, not a local absolute path, and must not contain `..`.
- `copy`, `move`, and `batchDelete` do not guarantee transaction semantics and may partially succeed.
- LOCAL presigned URLs use a fallback URL. NAS and SFTP have type definitions but no dedicated provider factories in this module.
- Secrets, signed URLs, and frontend upload tokens must not be logged in full.
- Large-file capabilities depend on the selected provider.

## Verification

```bash
mvn -f "peach-component/peach-storage/pom.xml" -DskipTests package
```


## Project conventions

- Backend documentation follows the current peach-cloud baseline: Java 21, Spring Boot 3.5.4, Spring Cloud 2025.0.0, and Spring Cloud Alibaba 2025.0.0.0.
- Frontend documentation applies only to peach-cloud-front, which is a separate Vue 3 + Vite + TypeScript project and is not part of the Maven reactor.
- Source, scripts, SQL, and Markdown files must stay UTF-8 without BOM. Do not document generated output such as 	arget/, .flattened-pom.xml, dependency caches, or IDE files as source layout.
- Commands and examples must be verifiable against the current repository. Do not include real secrets, tokens, private keys, production passwords, signed URLs, or complete sensitive payloads.

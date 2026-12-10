# peach-mongo

English | [中文](README.md)

`peach-mongo` provides MongoDB auto-configuration and a shared access entry point. Business modules integrate through `peach-mongo-starter`. The public API is the auto-configured `IMongoService` (`MongoTemplate` wrapper).

## Structure

| Module | Responsibility |
| --- | --- |
| `peach-mongo-autoconfigure` | Mongo configuration, auto-configuration and the `IMongoService` contract |
| `peach-mongo-starter` | Business integration dependency entry point |
| `peach-mongo-quickstart` | Minimal capability verification using an audit-log scenario |

```xml
<dependency>
    <groupId>com.peach</groupId>
    <artifactId>peach-mongo-starter</artifactId>
</dependency>
```

**Starter runtime contract:** `peach-mongo-starter` explicitly supplies the Spring Data MongoDB client. Because `PageInfo` is part of the public API, this module depends only on the PageHelper core (6.1.0), not its MyBatis Spring Boot Starter. Depending on `peach-mongo-autoconfigure` alone does not supply a MongoDB client. Runtime read/write behavior requires a reachable database.



Minimum configuration: `peach.mongo.uri`. Set `peach.mongo.database` when the URI does not include a database name. Transactions are off by default (`peach.mongo.transaction.enabled=false`) and require a replica set or sharded cluster.

Runnable sample code is in `peach-mongo-quickstart` and uses `IMongoService` for read, write, update, paging, count and delete. Set `peach.mongo.uri`, and `peach.mongo.database` when the URI has no database. Transactions are off by default and require a replica set or sharded cluster.

## Boundaries

- The starter does not deploy MongoDB.
- Mongo URI and credentials must come from secure configuration sources, never README or source code.
- Generic access APIs do not replace business aggregation queries, indexing or data-lifecycle design.
- Update documents for `updateOne` / `updateMany` must use operators such as `$set`.
- Document-schema evolution requires explicit old-data compatibility and migration planning.

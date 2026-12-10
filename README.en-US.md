# peach-cloud

English | [中文](README.md)

`peach-cloud` is an enterprise microservice project built on Java 21, Spring Boot 3.5.x and Spring Cloud 2025.x. The repository contains business services, the API gateway, reusable components, middleware starters, the frontend, deployment assets and engineering documentation.

## Repository Layout

```text
peach-cloud/
├── peach-auth/               # Authentication, users, roles, resources and permissions
├── peach-gateway/            # API gateway
├── peach-fileservice/        # File-domain service
├── peach-message/            # Messages, notices and push
├── peach-setting/            # Dictionaries, value sets and i18n configuration
├── peach-monitor/            # Monitoring and audit domain
├── peach-generator/          # Code generation domain
├── peach-scheduled/          # Distributed scheduler control plane
├── peach-common/             # Business-neutral shared foundations
├── peach-component/          # Reusable component starters
├── peach-middleware/         # Middleware starters
├── peach-cloud-front/        # Vue 3 + TypeScript + Vite frontend
├── docs/                     # Project design, integration and operations docs
└── deploy*/                  # Local and CI/CD deployment assets
```

Use the root `pom.xml`, `peach-dependencies/pom.xml` and frontend `package.json` as the version sources of truth.

## Starter Convention

Reusable capabilities under `peach-component` and `peach-middleware` follow the same public three-layer structure:

```mermaid
flowchart LR
    App[Business Service] --> Starter[*-starter]
    Starter --> Auto[*-autoconfigure]
    Quick[*-quickstart] --> Starter
    Auto --> Runtime[Contracts / Properties / Defaults / SPI]
```

- `*-autoconfigure`: public contracts, configuration binding, auto-configuration, default implementations and SPI/provider assembly.
- `*-starter`: minimal dependency entry point for business services.
- `*-quickstart`: runnable minimal integration sample; never a production dependency.
- `core`, `common`, `provider-*` and `transport-*` remain only when they have a real independent responsibility.
- Non-business starter families no longer use `example` / `*-example`; runnable examples use `quickstart`.

The auth, fileservice, gateway, generator, message, monitor and setting entry points use `@SpringBootApplication(scanBasePackages = "com.peach")` to retain Boot's default scan filters, without an additional `@ComponentScan`. Auto-configurations load through `AutoConfiguration.imports`, preventing early scanning from skipping conditional beans. Select Redis and Redisson starters by capability; each starter supplies its required client dependencies. Configuration metadata, runtime dependencies and scan boundaries are in [AGENTS.md](AGENTS.md) section 5.

## Module Navigation

### Business services

| Module | Responsibility |
| --- | --- |
| `peach-auth` | Login, users, organizations, roles, menus, resources and permissions |
| `peach-fileservice` | File business logic, metadata and storage integration |
| `peach-message` | Notices, inbox messages, tasks and push |
| `peach-setting` | Dictionaries, value sets, notifications and i18n configuration |
| `peach-monitor` | Runtime monitoring, audit and queries |
| `peach-generator` | Data sources, metadata, templates and code generation |
| `peach-scheduled` | Job definitions, state, execution history and scheduler control plane |
| `peach-gateway` | Unified ingress, authentication, authorization and gateway governance |

### Components

[`peach-component`](peach-component/README.en-US.md) contains reusable Captcha, Code, Email, Initialize, Observability, Scheduler, Storage and Virtual Thread capabilities.

### Middleware

[`peach-middleware`](peach-middleware/README.en-US.md) contains RocketMQ, Redis, Redisson, MongoDB, Sa-Token and OpenFeign integrations. Placeholder modules without a real starter implementation are not part of the reactor.

## Build

Full Maven build:

```bash
mvn clean package -Pdevelopment
```

Build and test a selected module with dependencies:

```bash
mvn -pl peach-component/peach-virtual-thread -am test -Pdevelopment
mvn -pl peach-middleware/peach-rocket -am test -Pdevelopment
```

Frontend build:

```bash
cd peach-cloud-front
npm install
npm run build
```

## Documentation Convention

- `README.md` is the Chinese primary document and `README.en-US.md` is the semantically equivalent English document. Features, configuration, APIs, commands, diagrams and limitations change together.
- Family READMEs provide positioning, dependencies, configuration, calls and boundaries. Guides for complex in-house modules and the validation handbook live in [`docs/`](docs/README.en-US.md). `*-quickstart` modules do not contain Markdown.
- Technical facts are grounded in current source, configuration, tests, POMs, SQL, quickstarts and version-matched official documentation.
- Architecture, call flows, state, lifecycle and data flow should prefer maintainable Mermaid / PlantUML / draw.io diagrams.

See [`AGENTS.md`](AGENTS.md) for repository Agent, Rule, Skill and centralized quality-gate conventions.

CI or explicitly requested local verification runs `node scripts/verify-changes.mjs`. Default agent delivery reviews source without automatically building or testing. The backend quality gate blocks new deterministic violations while retaining repository-wide historical findings and review candidates; explicitly requested strict checks cover the selected corrected files. See the [repository verification policy](AGENTS.md#7-按需验证与交付) for commands, CI behavior and the scope of this remediation.

## First-time database initialization

Seven JDBC applications use a shared Flyway V1 to initialize the schema and system data in a fresh empty database, including business codes and administration permissions. See [Peach Database](peach-database/README.en-US.md) for first-time initialization and the boundaries for existing development databases.

## Component integration examples

Runnable samples live in each family's `*-quickstart` module. Production modules depend only on the matching starter. Maven profiles `development`, `production` and `docker` select `dev`, `prod` and `docker`. `application.yml` only selects the profile; the environment file declares the application name and the Nacos import. Override the connection with `NACOS_SERVER_ADDR`, `NACOS_NAMESPACE_ID`, `NACOS_GROUP`, `NACOS_USERNAME` and `NACOS_PASSWORD`.

Publish Data ID `peach-quickstart.yml` in the `PEACH-CLOUD` group of the target namespace. Sample switches live under `quickstart.<capability>.demo` and only control whether a runner executes. They do not skip beans or real dependencies the application still requires. Capability settings keep their existing `peach.*`, `spring.*` and `rocketmq.*` prefixes. A Nacos namespace does not isolate Redis keys, databases, MQ topics or storage buckets. Do not commit accounts, passwords or signing credentials. Each family's own configuration and calls are in its README.

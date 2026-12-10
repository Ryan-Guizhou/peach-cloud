# Peach Cloud Docker CI/CD & Infrastructure

[中文](README.md)

`deploy-pipline` is the Docker infrastructure and continuous-delivery workspace for Peach Cloud. The operating goal is: **maintain one Jenkins Secret file, then let Jenkins/webhooks render runtime configuration, reconcile infrastructure, initialize data, selectively build, publish images, deploy applications, and verify the result without replacing the already-working GitLab/Jenkins/Nexus/Registry data.**

## Automation boundary

```mermaid
flowchart LR
    S[Secret file] --> J[Jenkins]
    G[GitLab Webhook] --> J
    J --> P[Read-only Existing DevOps checks]
    J --> R[Runtime Compose Reconcile]
    R --> M[Middleware / Observability]
    R --> D[MySQL / Mongo User / Nacos]
    R --> Q[RocketMQ Topic Reconcile]
    J --> B[Selective Maven launch / Frontend Build]
    B --> I[Registry Images]
    I --> A[Selected Applications]
    J --> C[Compatibility Report]
```

- The daily pipeline does not recreate existing GitLab, Jenkins, Nexus, Registry, or their external volumes.
- Runtime reconcile, idempotent initialization, credential rendering, and secret cleanup are in the [deploy guide](../docs/pipleline-deploy-guide.md) (Chinese).
- Do not delete volumes. The forbidden commands and the troubleshooting constraint are in the deploy guide.

## Private configuration

Use [`env/deploy.env.example`](env/deploy.env.example) as the template for a local private file or Jenkins Secret file. The Jenkins Credential ID is `peach-deploy-env`. Non-sensitive defaults are versioned in [`env/defaults.env`](env/defaults.env). Previous full env files remain compatible because private values override repository defaults.

## Jenkins build modes

- `BUILD_BRANCH=AUTO`: webhook/current SCM branch; manual builds may enter `main`, `develop`, or `feature/...`.
- `BUILD_MODE=AUTO`: resolve affected services from Git diff.
- `BUILD_MODE=SELECTED`: provide space- or comma-separated services in `DEPLOY_SERVICES`.
- `BUILD_MODE=ALL`: build every application.

Backend entries point directly to runnable `*-launch` Maven modules. Changes to shared modules, `.mvn/`, or repository build scripts safely expand the backend build scope.

## Cold start vs daily delivery

With an existing Jenkins/GitLab environment, daily delivery requires no manual bootstrap or initialization command. Only a brand-new Docker host with no Jenkins needs the one-time cold-start entry point:

```bash
PEACH_ENV_FILE=deploy-pipline/env/deploy.env \
  sh deploy-pipline/scripts/bootstrap/bootstrap.sh
```

## Documentation

- [Deploy guide (Chinese)](../docs/pipleline-deploy-guide.md)

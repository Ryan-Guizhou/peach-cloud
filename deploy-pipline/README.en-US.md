# Peach Cloud single-host deployment

[简体中文](README.md)

Docker Compose manages persistent infrastructure; Jenkins builds and releases applications. Existing component versions and external volumes remain unchanged. Harbor replaces the standalone registry. Prometheus and Grafana run by default; full observability is optional.

- [Initial installation and configuration (Chinese)](docs/startup-and-configuration.md)
- [Code push to automated deployment (Chinese)](docs/ci-cd.md)
- [Daily development quick start (Chinese)](docs/getting-started.md)
- [Architecture, resources and data migration (Chinese)](docs/architecture-and-operations.md)

After preparing the official Harbor installer directory and private configuration, run from the repository root:

```sh
sh deploy-pipline/scripts/ops/peach.sh bootstrap
sh deploy-pipline/scripts/ops/peach.sh health
```

Daily deployment only checks infrastructure; it does not start or recreate it. Existing DevOps containers are preserved by default; explicitly set PEACH_RECREATE_DEVOPS=true in a maintenance window to apply new settings. Never commit private deploy.env or certificate private keys.

# ADR: $0/Month Production Deployment (GCP e2-micro + Managed Free Tiers)

- **Linear
  Ticket:** [CHAT-26](https://linear.app/neronguyen/issue/NER-26/deploy-kmp-chatbackend-and-backing-services-on-dollar0-free-tier-stack)
- **Status:** Accepted
- **Date:** 2026-11-29

## Context

`KMP-ChatBackend` + `Android-ChatApp` need a `$0/month` live production URL for portfolio proof-of-work and real friend
testing, constrained by a single already-provisioned **GCP Always Free `e2-micro`** (`1 GB` RAM, `us-west1-b`, `PREMIUM`
tier `1 GB` free egress) and zero budget for paid cloud DBs/queues.

## Decision

Run a **hybrid free-tier topology** instead of cramming Postgres + RabbitMQ onto `1 GB` RAM or rewriting the Spring Boot
backend for Cloudflare Workers:

- **Compute & TLS:** 3 Docker containers on `e2-micro` (`172.28.0.0/24` bridge) — **Caddy** (`96m`, DuckDNS + auto Let's
  Encrypt, blocks `/swagger-ui` & `/actuator`), **Spring Boot** (`550m`/`750m` memswap, `SerialGC -Xmx224m`,
  `/liveness` + `/readiness`), and **local Redis** (`48m`, persistence off, `--maxmemory 24mb`, `messages` cache capped
  at `200`).
- **Managed External Free Tiers (US-West):** **Neon Postgres** (`-pooler`, `prepareThreshold=0`, Hikari
  `minimum-idle: 0`, `tcpKeepAlive: false`), **CloudAMQP** (`AMQPS 5671`), and **Brevo SMTP** (`587` STARTTLS).
- **Release & Mobile:** `ci.yml` pushes `linux/amd64` images to GHCR; manual `deploy.yml` runs SSH forced-command
  `/usr/local/bin/nerochat-deploy` with local health check + auto-rollback. `Android-ChatApp` ships signed R8 release
  APKs via GitHub Releases (`allowBackup="false"`, `35s` OkHttp `callTimeout`).

## Positive Outcomes

- **$0/month** ongoing cost with zero credit-card surprises on the `1 GB` RAM VM (offloading Postgres/RabbitMQ/SMTP).
- **Reversible & inspectable:** Standard Spring Boot + Docker + Caddy setup; no vendor lock-in to proprietary serverless
  runtimes.

## Negative Outcomes / Risks

- **Cold starts & latency:** Neon scale-to-zero wakes up in ~1–3s on first idle query (`connection-timeout: 20000`
  mitigates).
- **Single-VM SPOF & tight RAM:** `1 GB` RAM leaves minimal headroom; OOM or VM reboot causes brief downtime until
  restart.
- **Free-tier egress cap:** `1 GB/month` GCP `PREMIUM` egress requires keeping payloads/APKs off the VM (APKs served
  from GitHub Releases).

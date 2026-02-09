---
doc_id: redis-ha-spec
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/redis-ha-spec-v3.2.md
---
# Redis HA Spec — v3.2
v3.2 odak: reservation store sürekliliği ve degrade semantiği ile uyumlu HA.

## Minimum
- Redis Sentinel 3 node

## Production
- Redis Cluster + replicas
- AOF policy + backup

## Alerts
- failover_count, replication_lag, latency, memory, maxclients

## Failure Modes
- unavailable → pause
- degraded → DB fallback caps
- data loss → rebuild

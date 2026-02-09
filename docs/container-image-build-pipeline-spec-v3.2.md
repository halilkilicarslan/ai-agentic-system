---
doc_id: container-image-build-pipeline-spec
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-08
source_of_truth: docs/container-image-build-pipeline-spec-v3.2.md
---
# Container Image Build Pipeline Spec — v3.2
v3.2 odak: image immutability + SBOM/signing + canary rollout; ayrıca versioned tools ve PQ/migration dönemlerinde güvenli promotion.

## Policy
- Tag = git SHA (immutable)
- SBOM (CycloneDX) + cosign signature
- distroless/minimal base
- read-only rootfs uyumu

## CI
build → scan → SBOM → sign → push → canary → promote

## Rollout
- canary %10, 30 dk
- otomatik rollback (startup/error metrikleri)

## Perf
- pre-pull DaemonSet
- cold start target < 60s

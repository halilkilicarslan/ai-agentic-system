# Docs Governance Guide

Bu klasor, execution platformunun mimari, guvenlik, operasyon ve maliyet dokumantasyonunu tutar.
Bu dosya merkezi giris noktasi, metadata sozlesmesi ve durum takip kurallarini tanimlar.

## Amac ve Kullanim
- Yeni gelen ekipler once bu dosyayi, sonra [status board](status-board.md) ozetini okur.
- Her versiyonlu dokuman (`*-vX.Y.md`) frontmatter metadata ile takip edilir.
- Uygulama durumu checklist satirlarindan otomatik derlenir.

## Dokuman Envanteri

### Core Architecture and Contracts
- [Backend Architecture](backend-architecture-v3.2.md)
- [Frontend Architecture](frontend-architecture-v3.2.md)
- [Database Architecture](database-architecture-v3.2.md)
- [Agent Team Model](agent-team-model-v3.2.md)
- [Task Routing Static vs Delegated](task-routing-static-vs-delegated-v3.2.md)
- [GraphQL Schema Task Agent](graphql-schema-task-agent-v3.2.md)
- [Schema Evolution and Versioning Strategy](schema-evolution-versioning-spec-v3.2.md)
- [Persisted Queries Rollout and Registry](persisted-queries-rollout-spec-v3.2.md)
- [PQ Manifest Anti-Replay Addendum](pq-manifest-anti-replay-addon-v3.3.md)
- [Queue and DLQ Specification](queue-dlq-spec-v3.2.md)
- [GraphQL Limits vs Throughput Model](graphql-limits-throughput-model-v3.3.md)
- [RLS Policy Atomic Swap Pattern](rls-atomic-swap-pattern-v3.3.md)

### Security, Compliance and Governance
- [Audit Immutability Spec](audit-immutability-spec-v3.2.md)
- [Audit Key Rotation Runbook](audit-key-rotation-runbook-v3.2.md)
- [Legal Hold and Forensics Lifecycle](legal-hold-forensics-lifecycle-spec-v3.2.md)
- [Policy Binding for Agents](policy-binding-for-agents-v3.2.md)
- [Runner and Backend Security Spec](runner-backend-security-spec-v3.2.md)
- [Sandbox Baseline Spec](sandbox-baseline-spec-v3.2.md)
- [Seccomp Profiles Spec](seccomp-profiles-spec-v3.2.md)
- [Custom Seccomp Governance](custom-seccomp-governance-spec-v3.2.md)
- [Kubernetes Cosign Admission Policy](k8s-cosign-admission-policy-v3.3.md)
- [Kafka Security Spec](kafka-security-spec-v3.2.md)
- [Secrets and Credentials](secrets-and-credentials-v3.2.md)
- [Plugin Governance Specification](plugin-governance-spec-v3.2.md)
- [Enterprise Evidence Pack](enterprise-evidence-pack-v3.3.md)
- [Container Image Build Pipeline Spec](container-image-build-pipeline-spec-v3.2.md)

### Operations and Reliability
- [Operations Runbook](operations-runbook-v3.2.md)
- [On-Call Rotation and Escalation Policy](oncall-rotation-escalation-policy-v3.3.md)
- [Incident Post-Mortem Process](incident-postmortem-process-v3.3.md)
- [Chaos Experiment Catalog](chaos-experiment-catalog-v3.3.md)
- [HA and DR Strategy](ha-dr-strategy-v3.2.md)
- [Redis HA Spec](redis-ha-spec-v3.2.md)
- [Performance and Load Test Plan](performance-loadtest-plan-v3.2.md)

### Product Scope and DX
- [MVP Scope Freeze and Delivery Plan](mvp-scope-freeze-v3.2.md)
- [Developer Experience Pack](developer-experience-pack-v3.2.md)
- [UI Flows Team Task Board](ui-flows-team-task-board-v3.2.md)

### Cost, Billing and Fairness
- [LLM Budget Enforcement Spec](llm-budget-enforcement-spec-v3.2.md)
- [Tenant Fairness and Billing Correctness](tenant-fairness-billing-correctness-v3.2.md)
- [Billing Reconciliation and Dispute Process](billing-reconciliation-dispute-process-v3.3.md)
- [TCO Model and Pricing Validation](tco-pricing-validation-v3.3.md)

## Metadata Sozlesmesi
Her versiyonlu dokumanin en ustunde su frontmatter bulunur:

```yaml
---
doc_id: <basename-without-version>
version: <v3.2|v3.3>
status: <active|needs-review|deprecated|superseded>
owner: <platform-team|security-team|sre-team|finance-ops-team|product-team>
last_reviewed: <YYYY-MM-DD>
source_of_truth: <docs/<filename>.md>
---
```

Bu repodaki baslangic defaultlari:
- `status: active`
- `last_reviewed: 2026-02-08`

## Owner Alias Sozlugu
- `platform-team`: core architecture, API/contract ve genel platform akislar.
- `security-team`: guvenlik, compliance, sandbox, key/cert/policy alanlari.
- `sre-team`: on-call, incident, runbook, DR, chaos ve performans operasyonu.
- `finance-ops-team`: billing, fairness, reconciliation ve pricing yonetimi.
- `product-team`: MVP kapsam, fazlama ve delivery scope.

## Status Board Guncelleme
- Uretim komutu:
  - `bash scripts/docs/generate_status_board.sh`
- Dogrulama komutu:
  - `bash scripts/docs/validate_docs.sh`

Status board: [docs/status-board.md](status-board.md)

## Action Items Kaynagi
Incident sureci icin takip dosyasi: `/Users/iamhk/development/personal/agentic-system/ops/action-items.yml`

YAML sema (referans):
- `id`
- `title`
- `owner`
- `due`
- `status`
- `severity`
- `source_doc`
- `evidence_url`

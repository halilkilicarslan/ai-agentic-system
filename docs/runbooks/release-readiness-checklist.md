# Backend Release Readiness Checklist

Bu checklist, backend release oncesi "go/no-go" karari icin tek kaynak olarak kullanilir.
Durumlar her release adayi icin guncellenmelidir.

## Snapshot (2026-02-09)
- [x] `mvn -B -ntp -Dmaven.repo.local=.m2/repository test` basarili.
- [x] `bash scripts/backend/migration-lint.sh` basarili.
- [x] `bash scripts/backend/kafka-schema-compat.sh` basarili.
- [x] `bash scripts/backend/graphql-schema-gate.sh` basarili.
- [x] `bash scripts/docs/generate_status_board.sh` ve `bash scripts/docs/validate_docs.sh` basarili.
- [x] Frontend kalite kapilari (`npm run lint`, `npm run typecheck`, `npm run test`, `npm run e2e`, `npm run contract:check`) basarili.
- [x] Frontend tasarim sistemi `shadcn-vue@2.4.3` + Tailwind v4 ile aktif.
- [ ] Docker destekli ortamda Testcontainers E2E tam kosum (bu makinede Docker yok, testler skip).
- [ ] `cd-staging` workflow'u staging ortaminda uctan uca calisti.

## 1) Code and Contract Gates
- [ ] `ci-build.yml` green.
- [ ] `ci-contracts.yml` green.
- [ ] `ci-integration.yml` green.
- [ ] `ci-security.yml` green.
- [ ] Son release'ten beri GraphQL breaking degisiklik yok.
- [ ] Son release'ten beri Kafka schema compatibility ihlali yok.

## 2) Security and Access Controls
- [ ] Internal endpoint'lerde mTLS zorunlulugu dogrulandi.
- [ ] Runner JWT (`aud=backend`, `sub=runnerId`) dogrulama testleri green.
- [ ] Correlation ID zorunlulugu (`/internal/**`) dogrulandi.
- [ ] Drift endpoint dedup ve rate-limit kontrolleri green.
- [ ] Secrets staging/prod ortaminda guncel ve rotate edilmis.

## 3) Data and Migration Safety
- [ ] Flyway migration plani freeze edildi.
- [ ] `migration-lint.sh` sonucunda kritik hata yok.
- [ ] RLS cross-tenant negative suite green.
- [ ] Forward-fix rollback stratejisi release notunda kayitli.
- [ ] PQ grace linkage migration'i (`grace_previous_set_id`) uygulandi.
- [ ] DLQ persistence migration'i (`execution_dlq_events`) uygulandi.

## 4) Runtime and Messaging Health
- [ ] Kafka topic erisimi ve ACL dogrulamasi tamam.
- [ ] Redis erisimi ve budget mode gecisleri dogrulandi.
- [ ] Outbox relay backlog kabul edilebilir seviyede.
- [ ] DLQ redrive endpoint guardrails dogrulandi.
- [ ] Signature/kid verify akisi canli trafik benzeri testte gecti.

## 5) PQ and Rollout Discipline
- [ ] Aktif PQ set id/build id release notuna yazildi.
- [ ] Grace window degeri release icin onaylandi (default 2h, max 24h).
- [ ] Unknown hash reject davranisi smoke testte dogrulandi.
- [ ] Rollback authorization akisi test edildi.
- [ ] Release ordering uygulandi: DB -> backend accept-both -> consumer -> producer switch -> cleanup.

## 6) Observability and Incident Readiness
- [ ] Dashboard'da su metrikler gorunur: `pq_unknown_hash_count`, `pq_grace_mode_enabled`, `pq_manifest_rollback_count`, `execution_dlq_rate`, `budget_mode_changes_total`, `budget_reconcile_failures_total`.
- [ ] Alert kurallari staging'de yuklu: `alerts-prometheus-rule.yaml`.
- [ ] Runbook linkleri release ticket'a eklendi:
- [ ] `/Users/iamhk/development/personal/agentic-system/docs/runbooks/backend-staging-rollout.md`
- [ ] `/Users/iamhk/development/personal/agentic-system/docs/runbooks/pq-incident-response.md`
- [ ] `/Users/iamhk/development/personal/agentic-system/docs/runbooks/migration-backfill-safety.md`

## 7) Staging Go/No-Go
- [ ] Flyway migration adimi staging DB'de basarili.
- [ ] Deployment rollout basarili (`rollout status` green).
- [ ] Health/readiness ve temel GraphQL smoke testler green.
- [ ] PQ publish/switch drill basarili.
- [ ] Fault injection altinda DLQ ve retry davranisi beklenen.
- [ ] On-call bilgilendirmesi tamamlandi.

## 8) Frontend Go/No-Go
- [ ] `ci-frontend.yml` green.
- [ ] `ci-e2e.yml` green.
- [ ] `ci-contract.yml` green.
- [ ] `ci-security.yml` green.
- [ ] `ci-cross-repo-smoke.yml` green.
- [ ] Login + viewerContext query + en az bir mutation smoke basarili.
- [ ] Role-based UI guard (Viewer/Operator/Admin) stagingte dogrulandi.
- [ ] Same-origin reverse proxy ile `/graphql` CORS hatasi olmadan calisiyor.
- [ ] Diagnostics export redaction alanlari dogrulandi.

## 9) Sign-off
- [ ] Platform owner onayi.
- [ ] Security owner onayi.
- [ ] SRE owner onayi.
- [ ] Finance/Billing owner onayi (eger billing etkisi varsa).
- [ ] Final go karari release ticket'a yazildi.

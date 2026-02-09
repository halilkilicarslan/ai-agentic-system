---
doc_id: ui-flows-team-task-board
version: v3.2
status: active
owner: product-team
last_reviewed: 2026-02-09
source_of_truth: docs/ui-flows-team-task-board-v3.2.md
---

# UI Flows: Team Builder + Task Board — v3.2 (Vue 3)
Bu doküman, Vue 3 Control Panel üzerinde ekip/agent yönetimi ve task atama akışlarını tanımlar.

---

## 1) Bilgi Mimarisi (IA)
### Sol Menü
- Projects
- Teams
- Agents
- Tasks
- Executions
- Policies
- Budgets
- Evidence (Enterprise)

---

## 2) Ekran 1: Team Builder
### 2.1 Liste
- Team adı
- default_mode (STATIC/DELEGATED/AUTO)
- enabled
- last updated

### 2.2 Team Detail
Sekmeler:
1) Roles
2) Defaults
3) Constraints
4) Audit

**Roles Tab**
- Role listesi (TEAM_LEAD, BACKEND_DEV, FRONTEND_DEV, QA, SECURITY, RELEASE_MANAGER)
- Her role için:
  - Primary agent dropdown
  - Secondary agent dropdown (failover)
  - Priority
  - Constraints editor (JSON form)

**Defaults Tab**
- Default policy profile (opsiyonel)
- Default model profile
- Default budget profile
- Hybrid toggle: Static→Delegate fallback

**Audit Tab**
- Değişiklik geçmişi (kim, ne, ne zaman)
- CorrelationId link

---

## 3) Ekran 2: Agents
- Agent listesi (enabled, type, provider)
- Agent detail:
  - model profile
  - policy profile
  - budget profile
  - test-run (smoke) butonu

---

## 4) Ekran 3: Task Create / Assign
Alanlar:
- title, description
- mode: STATIC / DELEGATED / AUTO
- risk level
- labels
- repo scope hint (paths)
- requires human approval (policy ile uyumlu)
- team selection

CTA:
- Create Task
- Create & Run

---

## 5) Task Board (Kanban)
Kolonlar:
- NEW
- PLANNING (delegated)
- IN_PROGRESS
- QA_SECURITY
- WAITING_APPROVAL
- DONE
- FAILED

Her kart:
- assigned role/agent
- token usage estimate/actual
- gates status badges
- last event time

---

## 6) Task Timeline (Detay)
- Step graph
- Logs stream (SSE/WS)
- Artifacts list
- PR link
- Approve/Reject (if human approval step)

---

## 7) UX Edge Cases
- PQ unknown hash → banner + retry suggestion
- Budget exceeded → “pause” + admin action
- Provider restricted → allowed list göster

---

## 8) Kabul Kriterleri (P0)
- [ ] Team builder CRUD + role binding
- [ ] Task create: mod seçimi + team seçimi
- [ ] Task timeline: step/agent/gate görünür
- [ ] Approval gate UI

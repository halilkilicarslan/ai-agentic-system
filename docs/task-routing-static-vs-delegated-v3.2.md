---
doc_id: task-routing-static-vs-delegated
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-09
source_of_truth: docs/task-routing-static-vs-delegated-v3.2.md
---

# Task Routing: Static vs Delegated — v3.2
Bu doküman, Task’ın hangi agent(ler)e gideceğini belirleyen **Routing Engine** tasarımını tanımlar.

---

## 1) Ortak Arayüz
### 1.1 Plan Generator
`generatePlan(task) -> ExecutionPlan`

### 1.2 Step Assigner
`assign(step, team) -> agent_id`

### 1.3 Policy/Budget Binder
`bind(step, agent) -> effective_policy, effective_budget, effective_model`

---

## 2) Mod A: Static Routing (Rule Engine)
### 2.1 Girdiler
- task_type (enum)
- labels (set)
- repo_paths (optional hints)
- risk_level (LOW/MED/HIGH)
- requires_approval (bool)

### 2.2 Kurallar (YAML/DB)
Örnek YAML:
```yaml
rules:
  - match:
      labels: ["security"]
    assign:
      role: "SECURITY"
  - match:
      pathPrefix: "/frontend"
    assign:
      role: "FRONTEND_DEV"
  - match:
      taskType: "REFACTOR_BACKEND"
    assign:
      role: "BACKEND_DEV"
  - match:
      riskLevel: "HIGH"
    enforce:
      humanApproval: true
```

### 2.3 Çıktı (Plan)
- step listesi deterministik
- planVersion = hash(ruleset + task fields)

---

## 3) Mod B: Delegated (TeamLead/Planner)
### 3.1 Akış
1) İlk step: `PLAN_TASK` (role=TEAM_LEAD)
2) Planner çıktısı: `subtasks[]` (schema zorunlu)
3) Backend **validator** ile kontrol eder:
   - max_subtasks (örn: 6)
   - allowed_roles only
   - tool request policy ile uyumlu mu?
   - budget tahmini <= task budget
4) Step’ler oluşturulur ve assign edilir

### 3.2 Planner Output Schema (JSON)
```json
{
  "summary": "....",
  "subtasks": [
    {
      "title": "Refactor service layer",
      "role": "BACKEND_DEV",
      "filesHint": ["backend/src/..."],
      "toolsNeeded": ["git.diff", "mvn.test"],
      "risk": "MEDIUM"
    }
  ],
  "acceptance": ["All tests green", "No new Semgrep highs"]
}
```

### 3.3 Döngü/Loop Koruması
- max_tool_calls per step
- same-tool repetition detection (5x aynı arg)
- max_replan_count (2)

---

## 4) Hybrid: Auto → Delegate Fallback
Öneri: önce static plan dene, confidence düşükse delegate.
- trigger: file scope geniş, risk HIGH, önceki denemeler FAILED
- karar: policy ile (org-tier)

---

## 5) Retry / Attempt Sınıfları
- SAFE_RETRY: network timeout, provider 5xx
- UNSAFE_RETRY: side-effect tools, PR create, deploy

UNSAFE_RETRY için:
- requeue yerine manual triage veya compensation step

---

## 6) Kabul Kriterleri (P0)
- [ ] Static rule set versioning (hash + audit)
- [ ] Planner output strict validation
- [ ] Hybrid fallback toggle (org setting)
- [ ] Retry sınıfları enforcement

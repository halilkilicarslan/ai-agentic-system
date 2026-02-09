---
doc_id: policy-binding-for-agents
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-09
source_of_truth: docs/policy-binding-for-agents-v3.2.md
---

# Policy Binding for Agents — v3.2
Bu doküman, agent/role/task bazında **policy + budget + model** bağlama kurallarını tanımlar. Amaç: Delegated modda dahi agent’lerin “istediğini değil”, policy’nin izin verdiğini yapması.

---

## 1) Binding Sırası (Deterministic)
1) Org baseline policy (mandatory)
2) Project policy overrides
3) Team default policy
4) Role policy override (team)
5) Agent policy profile
6) Step-specific override (sadece allow daraltma)

**Kural:** Üst katman genişletemez; sadece daraltabilir.

---

## 2) Budget Binding
- task_token_budget: BudgetProfile(task) veya org defaults
- step_token_budget: role override > agent default > budget default
- reservation: task başında (estimated)
- enforcement: backend + LLM gateway + ledger

---

## 3) Tool Permissions
### 3.1 Allowlist
- tools: `git.read`, `git.write`, `mvn.test`, `npm.test`, `semgrep.scan` ...
- tool arg schema (JSON schema) ile validate
- side-effect classification: SAFE/UNSAFE

### 3.2 Delegated Mod Kuralı
Planner `toolsNeeded` ister; backend:
- tool allowlist check
- sandbox profile check
- UNSAFE tool ise `requiresApproval=true` zorunlu

---

## 4) Sandbox Profile Binding
- LOW: MINIMAL
- MED: PROCESS (cgroups+seccomp)
- HIGH: NETWORK default deny + allowlist
- CUSTOM: governance required (v3.2)

---

## 5) Approval Gates
Aşağıdaki durumlarda otomatik “HUMAN_APPROVAL” step eklenir:
- risk=HIGH
- UNSAFE tool
- cross-repo write
- secrets access (sensitive scope)

---

## 6) Audit
Her binding kararı audit event üretir:
- policy_effective_id
- budget_effective_id
- model_effective_id
- reason chain (hangi override’lar uygulandı)

---

## 7) Kabul Kriterleri (P0)
- [ ] Binding deterministik (aynı input → aynı effective)
- [ ] Üst katman genişletemez (only restrict)
- [ ] Delegated tool requests policy ile bloke edilir
- [ ] Approval step otomatik eklenir

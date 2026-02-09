---
doc_id: agent-team-model
version: v3.2
status: active
owner: platform-team
last_reviewed: 2026-02-09
source_of_truth: docs/agent-team-model-v3.2.md
---

# Agent Team Model — v3.2
Bu doküman, platformda **ekip kurma (Team)**, **agent tanımlama**, **rol atama** ve bunun **policy/budget/sandbox** ile bağlanmasını tanımlar. v3.2 mimarisindeki Runner/TEE/Gate/LLM Gateway bileşenlerine “ürün katmanı” ekler.

---

## 1) Hedefler
- Proje bazında **Team** oluşturma
- Team içinde **Role → Agent** bağlama (primary/secondary, öncelik)
- Her agent için:
  - model profili (Claude/local vs.)
  - tool izinleri (allowlist)
  - sandbox profili (seccomp/cgroups/egress)
  - bütçe (token/exec minute)
- Task’ları iki modla çalıştırma:
  - **Static routing**
  - **Delegated (TeamLead/Planner)**

## 2) Temel Kavramlar
### 2.1 Agent
Bir rolü yerine getiren “çalışan” tanımıdır. İnsan değil; LLM+policy+tools birleşimi.

**Önerilen AgentType seti**
- TEAM_LEAD (Planner)
- BACKEND_DEV
- FRONTEND_DEV
- QA
- SECURITY
- RELEASE_MANAGER
- DOCS (opsiyonel)

### 2.2 Role
Organizasyonel sorumluluk. Agent’ler role ile iş alır.

### 2.3 Team
Bir proje içinde agent seti + rol bağları + varsayılan strateji.

### 2.4 Policy Profile
Agent’in çalışma sınırlarını belirler:
- tool allowlist + arg policies
- file path allowlist
- network egress allowlist
- sandbox profile (seccomp)
- resource limits (cpu/mem/pids/walltime)
- max tool call count
- token budget / reservation

### 2.5 Model Profile
LLM tarafı:
- provider (Claude / local / fallback)
- max context tokens
- temperature
- safety flags
- caching policy

---

## 3) Veri Modeli (DB)
Aşağıdaki şema `database-architecture-v3.2.md` ile uyumlu (org_id/project_id zorunlu).

### 3.1 agent
- id (uuid)
- org_id (bigint)
- project_id (bigint, nullable: org-wide agent)
- name (text)
- agent_type (enum)
- enabled (bool)
- model_profile_id (uuid)
- policy_profile_id (uuid)
- default_budget_profile_id (uuid)
- created_at, updated_at

### 3.2 team
- id (uuid)
- org_id, project_id
- name
- default_mode (enum: STATIC, DELEGATED)
- default_strategy_id (uuid)
- created_at, updated_at

### 3.3 team_role_binding
- id (uuid)
- team_id
- role (enum)
- agent_id
- priority (int)   # 1 en yüksek
- constraints_json (jsonb)  # ör: {"maxRisk":"MEDIUM", "paths":["/frontend/**"]}
- is_primary (bool)
- created_at

### 3.4 role_policy_override (opsiyonel)
Role bazında policy override:
- id, team_id, role
- policy_profile_id

### 3.5 model_profile
- id, org_id
- provider (enum: CLAUDE, OPENAI, LOCAL)
- model_name
- max_input_tokens
- max_output_tokens
- temperature
- fallback_profile_id (uuid, nullable)
- caching_mode (enum: OFF, SAFE_DETERMINISTIC, AGGRESSIVE)
- created_at

### 3.6 policy_profile
- id, org_id
- name
- risk_level (enum LOW/MED/HIGH)
- sandbox_profile (enum MINIMAL/PROCESS/NETWORK/CUSTOM)
- tool_policy_json (jsonb)
- fs_policy_json (jsonb)
- net_policy_json (jsonb)
- resource_limits_json (jsonb)
- created_at

### 3.7 budget_profile
- id, org_id
- task_token_budget
- step_token_budget_default
- max_tool_calls
- max_execution_minutes
- created_at

---

## 4) RLS ve Güvenlik Kuralları
- Tüm tablolar `org_id` içerir.
- Backend her istek için `SET app.current_org_id = :orgId` yapar.
- RLS policy’leri org bazında enforce edilir.
- Cross-tenant negative test suite zorunlu.

---

## 5) Team Template Örnekleri
### 5.1 Web App Team
- TEAM_LEAD: Planner-1
- BACKEND_DEV: Java-Dev-1
- FRONTEND_DEV: Vue-Dev-1
- QA: QA-1
- SECURITY: Sec-1
- RELEASE_MANAGER: Rel-1

### 5.2 Hotfix Team
- TEAM_LEAD: Planner-1
- BACKEND_DEV: Java-Dev-1
- QA: QA-1

---

## 6) Kabul Kriterleri (P0)
- [ ] Team CRUD (create/update/disable)
- [ ] Role binding priority + constraints çalışıyor
- [ ] Agent policy/budget/model profilleri bağlanıyor
- [ ] RLS test suite (team/agent/task resolver’ları)

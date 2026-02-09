---
doc_id: plugin-governance-spec
version: v3.2
status: active
owner: security-team
last_reviewed: 2026-02-08
source_of_truth: docs/plugin-governance-spec-v3.2.md
---
# Plugin Governance Specification — v3.2
v3.2 odak: plugin’in ürünleşme evresine kontrollü hazırlık:
- MVP’de marketplace yok; Beta’da first-party only
- Admission → runtime enforcement binding
- Versioning: plugin policy hash + compat

## 0) v3.2 Delta
- Plugin policy hash envelope’a bağlandı (execution intent)
- Publisher key compromise recovery + versioned plugin manifests
- Marketplace “Hard NO” (MVP) uyumu

Ref: `mvp-scope-freeze-v3.2.md` ve `schema-evolution-versioning-spec-v3.2.md`.

---

## 1) Admission → Runtime Enforcement
1) signature/SBOM/provenance doğrula
2) permissions → sandbox policy template
3) intent’e plugin_policy_hash
4) runtime mismatch → quarantine
5) violation → plugin DISABLED + SecurityEvent

---

## 2) Versioning
- plugin manifest schema_version
- backward compat gate (CI)
- emergency revoke (Beta+)
